package dev.reviva.robot;
import java.time.*;
import org.json.*;
import static dev.reviva.robot.Session.Action.*;
public class SessionTest {
    static int n;
    static void ok(boolean b){if(!b)throw new AssertionError(n);n++;}
    static Session connected(){
        Session s=new Session();s.visible=s.online=true;s.bind(true);s.last=1000;return s;
    }
    public static void main(String[] args)throws Exception{
        for(int minutes:new int[]{1,5,15}){
            Session s=connected();s.stop();
            long now=1000+60000L*minutes;
            ok(s.resume(now,false)==NONE);
            s.visible=true;ok(s.resume(now,false)==POLL);
            ok(s.selected&&s.remembered);
        }
        Session lock=connected();lock.stop();lock.visible=true;ok(lock.resume(6000,false)==WAIT);
        ok(lock.resume(16000,false)==POLL);
        Session cold=new Session();cold.visible=cold.online=true;ok(cold.resume(60000,false)==NONE);
        cold.remembered=true;ok(cold.resume(60000,false)==RESTORE);
        cold.paused=true;ok(cold.resume(70000,false)==NONE);
        Session wifi=connected();wifi.online=false;ok(wifi.resume(4000,true)==WAIT);
        wifi.online=true;ok(wifi.resume(5000,true)==POLL);
        ok(wifi.resume(6000,true)==POLL);
        wifi.retryAt=90000;ok(wifi.resume(7000,true)==WAIT);
        wifi.reject();ok(wifi.resume(90001,true)==LOGIN);ok(!wifi.remembered);
        wifi.bind(true);ok(wifi.resume(90002,true)==POLL);
        wifi.detach();ok(wifi.resume(90003,true)==NONE);
        ok(!Session.background(true,true,true,1800000));ok(!Session.background(true,false,true,899999));
        ok(!Session.background(false,false,true,1800000));ok(!Session.background(true,false,false,1800000));
        ok(Session.background(true,false,true,1800000));
        ok(Session.nextSeconds(true,false,false)==120);ok(Session.nextSeconds(false,true,false)==60);
        ok(Session.nextSeconds(false,false,false)==30);ok(Session.nextSeconds(true,true,true)==15);
        Instant now=Instant.parse("2026-12-15T23:00:00Z");
        Profile profile=new Profile(new JSONObject("{deviceId:'00000000-0000-0000-0000-000000000001',components:[{id:'main',capabilities:[{id:'robotCleanerOperatingState'}]}]}"));
        for(Cloud.Control action:new Cloud.Control[]{Cloud.Control.CLEAN,Cloud.Control.PAUSE,Cloud.Control.HOME}){
            String cmd=Actions.name(action),state=action==Cloud.Control.CLEAN?"docked":"running";
            JSONObject op=new JSONObject().put("operatingState",new JSONObject().put("value",state).put("timestamp",now.toString()));
            JSONObject response=new JSONObject().put("components",new JSONObject().put("main",new JSONObject().put(Actions.CAP,op)));
            Reading r=new Reading(response,now);
            ok(!Actions.allowed(profile,r,true,action,now));
            op.put("supportedCommands",new JSONObject().put("value",new JSONArray().put(cmd)));
            ok(!Actions.allowed(profile,new Reading(response,now),true,action,now));
            op.put("supportedOperatingStateCommands",new JSONObject().put("value",new JSONArray().put(cmd)));
            r=new Reading(response,now);
            ok(Actions.allowed(profile,r,true,action,now));
            ok(!Actions.allowed(profile,r,false,action,now));
            ok(!Actions.allowed(profile,r,true,action,now.plusSeconds(46)));
            ok(!Actions.allowed(profile,r,true,Cloud.Control.WATER,now));
            JSONObject out=new JSONObject(Actions.body(profile,r,true,action,now)).getJSONArray("commands").getJSONObject(0);
            ok(out.getString("command").equals(cmd)&&out.getString("capability").equals(Actions.CAP));
            op.getJSONObject("operatingState").put("timestamp",now.minusSeconds(301).toString());
            ok(!Actions.allowed(profile,new Reading(response,now),true,action,now));
            op.getJSONObject("operatingState").put("timestamp",now.toString()).put("value","stuck");
            ok(!Actions.allowed(profile,new Reading(response,now),true,action,now));
        }
        Reading alerts=new Reading(new JSONObject("{components:{main:{battery:{battery:{value:20,timestamp:'"+now+"'}},robotCleanerOperatingState:{operatingState:{value:'error',timestamp:'"+now+"'}}}}}"),now);
        boolean[] flags=Alerts.flags(alerts,"OFFLINE",now);
        ok(flags[0]);ok(flags[1]);ok(flags[2]);ok(!flags[3]);
        for(boolean b:Alerts.flags(alerts,"UNKNOWN",now.plusSeconds(301)))ok(!b);
        Profile legacy=new Profile(new JSONObject("{deviceId:'00000000-0000-0000-0000-000000000002',components:[{id:'main',capabilities:[{id:'robotCleanerMovement'},{id:'robotCleanerCleaningMode'}]}]}"));
        Reading old=new Reading(new JSONObject("{components:{main:{robotCleanerMovement:{robotCleanerMovement:{value:'idle',timestamp:'"+now+"'}},robotCleanerCleaningMode:{robotCleanerCleaningMode:{value:'stop',timestamp:'"+now+"'}}}}}"),now);
        ok(Actions.body(legacy,old,true,Cloud.Control.CLEAN,now).contains("setRobotCleanerCleaningMode"));
        ok(Actions.body(legacy,old,true,Cloud.Control.HOME,now).contains("homing"));
        ok(!Actions.allowed(legacy,old,true,Cloud.Control.PAUSE,now));
        ok(!Actions.allowed(legacy,old,true,Cloud.Control.CLEAN,now.plusSeconds(301)));
        ok(!Actions.allowed(legacy,old,false,Cloud.Control.HOME,now));
        legacy.capabilities.add(Actions.CAP);
        ok(!Actions.allowed(legacy,old,true,Cloud.Control.HOME,now));
        System.out.println(n+" session, network and command checks OK");
    }
}
