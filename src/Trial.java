package dev.reviva.robot;
import java.util.*;
import java.time.*;
import org.json.*;

/** One supervised attempt. No network or credentials in this policy. */
final class Trial {
    static final String GENERIC="operationalState";
    static final class Route {
        final String capability,command,arg;
        Route(String c,String n,String a){capability=c;command=n;arg=a;}
        String label(){return capability+" · "+command+(arg.isEmpty()?"":"("+arg+")");}
        String body()throws Exception{
            JSONArray args=new JSONArray();
            if(!arg.isEmpty())args.put(arg);
            JSONObject o=new JSONObject().put("component","main").put("capability",capability)
                .put("command",command).put("arguments",args);
            return new JSONObject().put("commands",new JSONArray().put(o)).toString();
        }
    }
    static boolean same(Profile before,Profile after){
        return before!=null&&after!=null&&before.id.equals(after.id)&&before.label.equals(after.label)
            &&before.cleaner()&&after.cleaner()&&before.capabilities.equals(after.capabilities);
    }
    static boolean duplicate(Cloud.Control action,String last,long delta){
        return delta>=0&&delta<15000&&action.name().equals(last);
    }
    static boolean within(long now,long start){return now>=start&&now-start<30000;}
    static boolean known(Reading.Item i,Instant now,String... values){
        return i!=null&&i.age(now)!=Reading.Age.UNKNOWN&&Arrays.asList(values).contains(i.raw);
    }
    static Route route(Profile p,Reading r,boolean online,Cloud.Control a,Instant now){
        if(!online||p==null||!p.cleaner()||r==null||r.fetched.isAfter(now)||r.fetched.isBefore(now.minusSeconds(90)))return null;
        Reading.Item op=r.items.get(Actions.CAP),move=r.items.get(Actions.MOV),mode=r.items.get(Actions.MODE);
        if(move!=null&&!known(move,now,"charging","idle","cleaning","pause","homing"))return null;
        if(p.capabilities.contains(Actions.CAP)){
            if(!known(op,now,"charging","docked","running","stopped","paused","seekingCharger"))return null;
            if(a!=Cloud.Control.STOP){
                String cmd=Actions.name(a);
                if(cmd.isEmpty()||!r.current.contains(cmd))return null;
                if(op.age(now)==Reading.Age.RECENT&&!Actions.allowed(p,r,true,a,now))return null;
                return new Route(Actions.CAP,cmd,"");
            }
        }
        if((a==Cloud.Control.PAUSE||a==Cloud.Control.STOP)&&p.capabilities.contains(GENERIC)){
            String cmd=a==Cloud.Control.PAUSE?"pause":"stop";
            Reading.Item g=r.items.get(GENERIC);
            if(r.generic.contains(cmd)&&known(g,now,"running","paused","stopped")&&
                (g.age(now)==Reading.Age.OLD||"running".equals(g.raw)||(a==Cloud.Control.STOP&&"paused".equals(g.raw))))
                return new Route(GENERIC,cmd,"");
            return null;
        }
        if(!p.capabilities.contains(Actions.MOV)||move==null)return null;
        boolean old=move.age(now)==Reading.Age.OLD;
        if(a==Cloud.Control.HOME){
            if(!old&&!("cleaning".equals(move.raw)||"idle".equals(move.raw)||"pause".equals(move.raw)))return null;
            return new Route(Actions.MOV,"setRobotCleanerMovement","homing");
        }
        if(!p.capabilities.contains(Actions.MODE)||!known(mode,now,"auto","stop","part","repeat","manual","map"))return null;
        if(a==Cloud.Control.CLEAN&&(old||"idle".equals(move.raw)||"charging".equals(move.raw)))
            return new Route(Actions.MODE,"setRobotCleanerCleaningMode","auto");
        if(a==Cloud.Control.STOP&&(old||"cleaning".equals(move.raw)||"pause".equals(move.raw)||"homing".equals(move.raw)))
            return new Route(Actions.MODE,"setRobotCleanerCleaningMode","stop");
        return null;
    }
    // Only the legacy CLEAN path has a positive field observation.
    static boolean cleanShortcut(Profile p,Reading r,boolean online,Cloud.Control action,Instant now){
        if(action!=Cloud.Control.CLEAN||p==null||p.capabilities.contains(Actions.CAP))return false;
        Route path=route(p,r,online,action,now);
        return path!=null&&Actions.MODE.equals(path.capability)&&"setRobotCleanerCleaningMode".equals(path.command)&&"auto".equals(path.arg);
    }
    static boolean directClean(Profile p,Reading r,boolean online,Cloud.Control action,Instant now){
        if(!cleanShortcut(p,r,online,action,now)||r.fetched.isBefore(now.minusSeconds(45)))return false;
        Reading.Item movement=r.recent(Actions.MOV,now),mode=r.recent(Actions.MODE,now);
        if(movement==null||mode==null||!Arrays.asList("idle","charging").contains(movement.raw)||
            !Arrays.asList("auto","stop").contains(mode.raw))return false;
        for(String key:new String[]{GENERIC,Actions.CAP}){
            Reading.Item extra=r.recent(key,now);
            if(extra!=null&&!Arrays.asList("idle","charging","docked","stopped","standby").contains(extra.raw))return false;
        }
        return true;
    }
    static String status(JSONObject response){
        JSONArray results=response.optJSONArray("results");
        if(results==null||results.length()!=1||results.optJSONObject(0)==null)return "UNKNOWN";
        String value=results.optJSONObject(0).optString("status","");
        return Arrays.asList("ACCEPTED","COMPLETED","FAILED","REJECTED","PENDING","CANCELLED").contains(value)?value:"UNKNOWN";
    }
}
