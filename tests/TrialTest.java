package dev.reviva.robot;
import org.json.*;
import java.time.*;
import static dev.reviva.robot.Cloud.Control.*;

public class TrialTest {
    static int checks;
    static void ok(boolean v){if(!v)throw new AssertionError("Trial "+(checks+1));checks++;}
    static Instant now=Instant.parse("2026-12-15T20:00:00Z");
    static Profile profile(int n)throws Exception{
        return new Profile(new JSONObject("{label:'Robot',deviceId:'00000000-0000-0000-0000-00000000000"+n+"',components:[{id:'main',capabilities:[{id:'robotCleanerMovement'},{id:'robotCleanerCleaningMode'}]}]}"));
    }
    static Reading data(String movement,String mode,Instant stamp)throws Exception{
        JSONObject main=new JSONObject();
        for(String k:new String[]{Actions.MOV,Actions.MODE}){
            String v=k.equals(Actions.MOV)?movement:mode;
            if(v!=null)main.put(k,new JSONObject().put(k,new JSONObject().put("value",v).put("timestamp",stamp.toString())));
        }
        return new Reading(new JSONObject().put("components",new JSONObject().put("main",main)),now);
    }
    public static void main(String[] args)throws Exception{
        Profile p=profile(1);
        Instant old=now.minusSeconds(86400);
        Reading stale=data("charging","auto",old);
        ok(!Actions.allowed(p,stale,true,CLEAN,now));
        ok(Trial.cleanShortcut(p,stale,true,CLEAN,now));
        ok(Trial.cleanShortcut(p,data("idle","auto",now),true,CLEAN,now));
        ok(!Trial.cleanShortcut(p,stale,false,CLEAN,now));
        ok(!Trial.cleanShortcut(p,stale,true,CLEAN,now.plusSeconds(91)));
        ok(!Trial.cleanShortcut(p,data("alarm","auto",now),true,CLEAN,now));
        ok(!Trial.cleanShortcut(p,data("cleaning","auto",now),true,CLEAN,now));
        ok(!Trial.cleanShortcut(p,data("idle",null,old),true,CLEAN,now));
        for(Cloud.Control c:Cloud.Control.values())if(c!=CLEAN)ok(!Trial.cleanShortcut(p,stale,true,c,now));
        Profile modern=profile(1);modern.capabilities.add(Actions.CAP);
        ok(!Trial.cleanShortcut(modern,stale,true,CLEAN,now));
        Reading prior=new Reading(new JSONObject("{components:{main:{}}}"),now.minusSeconds(6));
        ok(data("cleaning","auto",now).cleanEvidence(prior).equals("NEW_CLEANING"));
        ok(data("charging","auto",now).cleanEvidence(prior).equals("NEW_OTHER"));
        ok(stale.cleanEvidence(prior).equals("NO_NEW_MOTION"));
        ok(data("cleaning","auto",now.minusSeconds(8)).cleanEvidence(prior).equals("NO_NEW_MOTION"));
        ok(!Actions.allowed(p,stale,true,HOME,now));
        ok(Trial.route(p,stale,true,CLEAN,now).body().contains("[\"auto\"]"));
        ok(Trial.route(p,stale,true,HOME,now).body().contains("[\"homing\"]"));
        ok(Trial.route(p,stale,true,STOP,now).body().contains("[\"stop\"]"));
        ok(Trial.route(p,stale,true,PAUSE,now)==null);
        ok(Trial.route(p,data("charging","auto",now),true,HOME,now)==null);
        ok(Trial.route(p,data("cleaning","auto",now),true,CLEAN,now)==null);
        ok(Trial.route(p,data("cleaning","auto",now),true,STOP,now)!=null);
        ok(Trial.route(p,data("idle",null,old),true,CLEAN,now)==null);
        for(Cloud.Control c:Cloud.Control.values()){
            ok(Trial.route(p,stale,false,c,now)==null);
            ok(Trial.route(p,stale,true,c,now.plusSeconds(91))==null);
            ok(Trial.route(p,data("alarm","auto",old),true,c,now)==null);
            ok(Trial.route(p,data("powerOff","auto",old),true,c,now)==null);
            ok(Trial.route(p,data("idle","stop",now.plusSeconds(1)),true,c,now)==null);
            ok(Trial.route(p,null,true,c,now)==null);
        }
        ok(Trial.same(p,profile(1)));ok(!Trial.same(p,profile(2)));
        ok(Trial.within(29999,0));ok(!Trial.within(30000,0));ok(!Trial.within(1,2));
        p.capabilities.add(Trial.GENERIC);ok(!Trial.same(p,profile(1)));
        ok(Trial.route(p,stale,true,PAUSE,now)==null);
        Reading g=new Reading(new JSONObject("{components:{main:{operationalState:{operationalState:{value:'running',timestamp:'"+now+"'},supportedCommands:{value:['pause','stop']}}}}}"),now);
        ok(Trial.route(p,g,true,PAUSE,now).body().contains("\"command\":\"pause\""));
        ok(Trial.route(p,g,true,STOP,now).body().contains("\"command\":\"stop\""));
        p.capabilities.add(Actions.CAP);
        ok(Trial.route(p,stale,true,HOME,now)==null);
        Reading m=new Reading(new JSONObject("{components:{main:{robotCleanerOperatingState:{operatingState:{value:'running',timestamp:'"+old+"'},supportedOperatingStateCommands:{value:['pause','goHome']}}}}}"),now);
        ok(Trial.route(p,m,true,PAUSE,now)!=null);ok(Trial.route(p,m,true,CLEAN,now)==null);
        ok(Trial.route(p,m,true,HOME,now)!=null);
        ok(Trial.status(new JSONObject("{results:[{status:'ACCEPTED'}]}")).equals("ACCEPTED"));
        ok(Trial.status(new JSONObject("{results:[{status:'COMPLETED'}]}")).equals("COMPLETED"));
        ok(Trial.status(new JSONObject("{results:[{status:'private'}]}")).equals("UNKNOWN"));
        ok(Trial.status(new JSONObject()).equals("UNKNOWN"));
        ok(Trial.status(new JSONObject("{results:[{status:'ACCEPTED'},{status:'FAILED'}]}")).equals("UNKNOWN"));
        ok(Trial.duplicate(CLEAN,"CLEAN",14999));
        ok(!Trial.duplicate(CLEAN,"CLEAN",15000));
        ok(!Trial.duplicate(STOP,"CLEAN",100));
        ok(!Trial.duplicate(PAUSE,"CLEAN",100));
        System.out.println(checks+" supervised checks OK");
    }
}
