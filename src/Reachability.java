package dev.reviva.robot;
import java.time.*;
import java.util.*;
import org.json.*;

/** Tracks the partner's health indication only. No battery, movement or LAN inference. */
final class Reachability {
    static final class Sample {
        final String raw;
        final Instant changed;
        Sample(String state,Instant stamp){raw=state;changed=stamp;}
        static Sample parse(JSONObject json,String id){
            if(!Cloud.validId(id)||!id.equalsIgnoreCase(json.optString("deviceId","")))return new Sample("ID_UNKNOWN",null);
            String raw=json.optString("state","UNKNOWN");
            if(!Arrays.asList("ONLINE","OFFLINE","UNHEALTHY").contains(raw))raw="UNKNOWN";
            Instant changed=null;
            try{changed=OffsetDateTime.parse(json.optString("lastUpdatedDate","")).toInstant();}catch(Exception ignore){}
            return new Sample(raw,changed);
        }
    }
    Sample last=new Sample("NONE",null);
    Instant checked;
    long start=-1,lastTick=-1;
    int negatives,unstable;
    String state="UNKNOWN";
    final ArrayDeque<String> events=new ArrayDeque<>();
    void reset(){
        state="UNKNOWN";last=new Sample("NONE",null);checked=null;
        lastTick=start=-1;negatives=unstable=0;
    }
    void accept(Sample next,long tick,Instant now){
        if(lastTick<0||tick<lastTick||tick-lastTick>90000)reset();
        lastTick=tick;checked=now;last=next;
        if("OFFLINE".equals(next.raw)){
            if(start<0||!Objects.equals(firstChange,next.changed)){firstChange=next.changed;start=tick;negatives=1;}
            else if(tick-start>=10000)negatives=2;
            state=negatives>=2?"OFFLINE":"CHECKING";
        }else{
            start=-1;negatives=0;
            state="ONLINE".equals(next.raw)?"ONLINE":"UNKNOWN";
        }
        unstable=state.equals("ONLINE")?0:Math.min(10,unstable+1);
        if(events.size()==8)events.removeFirst();
        events.addLast(now+" /health "+last.raw+" -> "+state+" changed="+last.changed);
    }
    // A repeated partner record can justify offering an attended attempt only.
    static boolean repeated(Sample sample,Instant stamp,Instant now){
        return stamp!=null && "OFFLINE".equals(sample.raw) && stamp.equals(sample.changed)
            && !stamp.isAfter(now.minusSeconds(300));
    }
    Instant attendedStamp(long tick,Instant now){
        if(!"OFFLINE".equals(state)||tick<lastTick||tick-lastTick>=90000||
           !repeated(last,last.changed,now)||!last.changed.equals(firstChange))return null;
        return last.changed;
    }
    Instant firstChange;
    int interval(int normal){
        if(state.equals("ONLINE"))return normal;
        if(state.equals("CHECKING"))return 12;
        return unstable<=2?15:unstable<=4?30:60;
    }
    String diagnostic(){
        return "cloud="+state+" / health="+last.raw+" / checked="+checked+
            " / changed="+last.changed+" / offlineChecks="+negatives+"\n"+String.join("\n",events);
    }
}
