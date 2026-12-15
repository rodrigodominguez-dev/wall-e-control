package dev.reviva.robot;
import org.json.*;
import java.time.*;
import java.util.*;

final class Actions {
    static final String CAP="robotCleanerOperatingState";
    static String name(Cloud.Control action){
        switch(action){
            case CLEAN:return "start";
            case PAUSE:return "pause";
            case HOME:return "goHome";
            default:return "";
        }
    }
    static boolean contains(JSONObject node,String key,String name){
        JSONObject wrapper=node.optJSONObject(key);
        JSONArray list=wrapper==null?null:wrapper.optJSONArray("value");
        if(list==null)return false;
        for(int i=0;i<list.length();i++)if(name.equals(list.optString(i)))return true;
        return false;
    }
    static final String MOV="robotCleanerMovement",MODE="robotCleanerCleaningMode";
    enum Block { READY, DEVICE, HEALTH, UNSUPPORTED, NO_STATE, OLD, NOT_LISTED, STATE }
    static Block reason(Profile p,Reading r,boolean online,Cloud.Control a,Instant now){
        if(p==null||!p.cleaner())return Block.DEVICE;
        if(!online)return Block.HEALTH;
        boolean modern=p.capabilities.contains(CAP);
        if(name(a).isEmpty()||(!modern&&(!p.capabilities.contains(MOV)||a==Cloud.Control.PAUSE||
            (a==Cloud.Control.CLEAN&&!p.capabilities.contains(MODE)))))return Block.UNSUPPORTED;
        if(r==null)return Block.NO_STATE;
        Reading.Item item=r.items.get(modern?CAP:MOV);
        if(item==null)return Block.NO_STATE;
        if(item.age(now)!=Reading.Age.RECENT||r.fetched.isBefore(now.minusSeconds(45))||r.fetched.isAfter(now))return Block.OLD;
        if(!modern){
            if(a==Cloud.Control.HOME)return Arrays.asList("cleaning","pause","idle").contains(item.raw)?Block.READY:Block.STATE;
            Reading.Item mode=r.items.get(MODE);
            if(mode==null)return Block.NO_STATE;
            if(mode.age(now)!=Reading.Age.RECENT)return Block.OLD;
            return "stop".equals(mode.raw)&&Arrays.asList("charging","idle").contains(item.raw)?Block.READY:Block.STATE;
        }
        if(!r.current.contains(name(a)))return Block.NOT_LISTED;
        boolean valid=a==Cloud.Control.CLEAN?Arrays.asList("paused","docked","charging","stopped").contains(item.raw):
            a==Cloud.Control.PAUSE?"running".equals(item.raw):Arrays.asList("running","paused","stopped").contains(item.raw);
        return valid?Block.READY:Block.STATE;
    }
    static boolean allowed(Profile p,Reading r,boolean online,Cloud.Control a,Instant now){
        return reason(p,r,online,a,now)==Block.READY;
    }
    static String route(Profile p,Cloud.Control a){
        if(p.capabilities.contains(CAP))return CAP+" · "+name(a);
        return a==Cloud.Control.HOME?"setRobotCleanerMovement(homing)":"setRobotCleanerCleaningMode(auto)";
    }
    static String body(Profile profile,Reading reading,boolean online,Cloud.Control action,Instant now)throws Exception{
        if(!allowed(profile,reading,online,action,now))throw new IllegalStateException();
        boolean modern=profile.capabilities.contains(CAP),home=action==Cloud.Control.HOME;
        String cap=modern?CAP:home?MOV:MODE;
        String cmd=modern?name(action):home?"setRobotCleanerMovement":"setRobotCleanerCleaningMode";
        JSONArray args=new JSONArray();
        if(!modern)args.put(home?"homing":"auto");
        JSONObject command=new JSONObject().put("component","main").put("capability",cap).put("command",cmd).put("arguments",args);
        return new JSONObject().put("commands",new JSONArray().put(command)).toString();
    }
}
