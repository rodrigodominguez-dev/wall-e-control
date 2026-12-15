package dev.reviva.robot;
import java.time.*;
import org.json.*;
import static dev.reviva.robot.Cloud.Control.*;
public class HealthTest {
    static int count;
    static void check(boolean ok){if(!ok)throw new AssertionError("health "+(count+1)); count++;}
    static Reachability.Sample sample(String s){return new Reachability.Sample(s,null);}
    public static void main(String[] args)throws Exception{
        String id="00000000-0000-0000-0000-000000000001";
        Instant now=TrialTest.now;
        JSONObject doc=new JSONObject().put("state","ONLINE").put("deviceId",id).put("lastUpdatedDate",now.minusSeconds(86400).toString());
        Reachability.Sample online=Reachability.Sample.parse(doc,id);
        check(online.raw.equals("ONLINE"));check(online.changed.isBefore(now));
        check(Reachability.Sample.parse(doc,id.replace("1","2")).raw.equals("ID_UNKNOWN"));
        check(Reachability.Sample.parse(new JSONObject(),id).raw.equals("ID_UNKNOWN"));
        Reachability h=new Reachability();
        h.accept(online,0,now);check(h.state.equals("ONLINE"));
        h.accept(sample("OFFLINE"),1000,now);check(h.state.equals("CHECKING"));check(h.interval(120)==12);
        h.accept(sample("OFFLINE"),5000,now);check(!h.state.equals("OFFLINE"));
        h.accept(online,13000,now);check(h.state.equals("ONLINE"));check(h.negatives==0);
        h.accept(sample("OFFLINE"),20000,now);
        h.accept(sample("OFFLINE"),32000,now);check(h.state.equals("OFFLINE"));check(h.interval(120)==15);
        h.accept(sample("UNHEALTHY"),34000,now);check(h.state.equals("UNKNOWN"));
        h.accept(sample("OFFLINE"),40000,now);check(h.state.equals("CHECKING"));
        h.accept(sample("POLL_FAILED"),42000,now);check(h.state.equals("UNKNOWN"));
        h.accept(sample("OFFLINE"),52000,now);check(h.negatives==1);
        h.accept(sample("OFFLINE"),190000,now);check(h.state.equals("CHECKING"));
        h.accept(online,210000,now);check(h.state.equals("ONLINE"));check(h.interval(30)==30);
        check(!h.diagnostic().contains(id));check(h.events.size()==8);
        JSONArray log=new JSONArray();
        for(int n=1;n<=55;n++)log=Journal.merge(log,n,"CLEAN","auto",0);
        check(log.length()==50);
        log=Journal.merge(log,55,"CLEAN","auto",1);check(log.length()==50);
        check(log.getJSONObject(0).getInt("seen")==1);check(log.getJSONObject(49).getLong("time")==6);
        Profile p=TrialTest.profile(1);
        Reading fresh=TrialTest.data("charging","auto",now);
        check(Trial.directClean(p,fresh,true,CLEAN,now));
        check(!Trial.directClean(p,fresh,false,CLEAN,now));
        check(!Trial.directClean(p,fresh,true,CLEAN,now.plusSeconds(46)));
        check(!Trial.directClean(p,TrialTest.data("charging","auto",now.minusSeconds(301)),true,CLEAN,now));
        check(!Trial.directClean(p,TrialTest.data("cleaning","auto",now),true,CLEAN,now));
        check(!Trial.directClean(p,TrialTest.data("alarm","auto",now),true,CLEAN,now));
        check(!Trial.directClean(p,fresh,true,PAUSE,now));
        check(!Trial.directClean(p,fresh,true,HOME,now));
        check(!Trial.directClean(p,fresh,true,STOP,now));
        check(Trial.route(p,fresh,true,CLEAN,now).body().contains("setRobotCleanerCleaningMode"));
        System.out.println(count+" health, journal and one-tap checks OK");
    }
}
