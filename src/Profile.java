package dev.reviva.robot;
import java.util.*;
import org.json.*;
final class Profile {
    final Set<String> capabilities=new TreeSet<>();
    final String label,id;
    Profile(JSONObject device)throws Exception{
        id=device.getString("deviceId");
        if(!Cloud.validId(id))throw new IllegalArgumentException();
        label=device.optString("label",device.optString("name","Robot"));
        JSONArray parts=device.optJSONArray("components");
        if(parts==null)return;
        for(int i=0;i<parts.length();i++){
            JSONObject part=parts.getJSONObject(i);
            if(!"main".equals(part.optString("id")))continue;
            JSONArray caps=part.optJSONArray("capabilities");
            if(caps==null)continue;
            for(int j=0;j<caps.length();j++){
                String name=caps.getJSONObject(j).optString("id","");
                if(name.matches("[a-zA-Z0-9._-]{1,96}"))capabilities.add(name);
            }
        }
    }
    boolean cleaner(){
        for(String s:capabilities)if(s.startsWith("robotCleaner")||s.startsWith("samsungce.robotCleaner"))return true;
        return false;
    }
    boolean refreshable(){return cleaner()&&capabilities.contains("refresh");}
    String refreshBody()throws Exception{
        if(!refreshable())throw new IllegalStateException();
        JSONObject command=new JSONObject().put("component","main").put("capability","refresh").put("command","refresh").put("arguments",new JSONArray());
        return new JSONObject().put("commands",new JSONArray().put(command)).toString();
    }
    static boolean accepted(JSONObject response){
        JSONArray results=response.optJSONArray("results");
        if(results==null||results.length()!=1||results.optJSONObject(0)==null)return false;
        String s=results.optJSONObject(0).optString("status","");
        return s.equals("ACCEPTED")||s.equals("COMPLETED");
    }
}
