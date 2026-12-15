package dev.reviva.robot;
import org.json.*;
public class CloudTest {
    static int n;
    static void check(boolean v){if(!v)throw new AssertionError(n);n++;}
    public static void main(String[] args)throws Exception{
        String id="00000000-0000-0000-0000-000000000001";
        check(!Cloud.validId("../bad"));check(Cloud.validId(id));
        JSONObject device=new JSONObject("{deviceId:'"+id+"',label:'fixture',components:[{id:'main',capabilities:[{id:'robotCleanerMovement'}]}]}");
        JSONObject list=new JSONObject().put("items",new JSONArray().put(device));
        check(Cloud.candidates(list).size()==1);
        device.put("deviceId","invalid");check(Cloud.candidates(list).isEmpty());
        device.put("deviceId",id).put("components",new JSONArray("[{id:'main',capabilities:[{id:'switch'}]}]"));
        check(Cloud.candidates(list).isEmpty());
        JSONObject data=new JSONObject("{components:{main:{battery:{battery:{value:48}},robotCleanerMovement:{robotCleanerMovement:{value:'homing'}}}}}");
        check(new Reading(data,java.time.Instant.now()).items.get("battery").raw.equals("48"));check(new Reading(data,java.time.Instant.now()).items.get("robotCleanerMovement").raw.equals("homing"));
        JSONObject attr=data.getJSONObject("components").getJSONObject("main").getJSONObject("battery").getJSONObject("battery");
        for(Object bad:new Object[]{101,-1,JSONObject.NULL,"48",3.2}){
            attr.put("value",bad);check(!new Reading(data,java.time.Instant.now()).items.containsKey("battery"));
        }
        check(new Reading(new JSONObject("{components:{main:{}}}"),java.time.Instant.now()).items.isEmpty());
        check(Cloud.delay(1)==30&&Cloud.delay(2)==60&&Cloud.delay(99)==120);
        check(Cloud.retry(401,0)==0&&Cloud.retry(403,0)==0);
        check(Cloud.retry(429,0)==120);
        check(Cloud.retry(0,0)==30&&Cloud.retry(503,1)==60);
        for(Cloud.Control c:Cloud.Control.values())check(!Cloud.canSend(c));
        try{Cloud.get("bad","");throw new AssertionError();}catch(Cloud.Failure e){check(e.code==401);}
        System.out.println(n+" cloud checks OK");
    }
}
