package dev.reviva.robot;
import java.net.*;
import java.util.*;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Cloud {
    static final class Failure extends IOException {
        final int code;
        Failure(int code){this.code=code;}
    }
    static boolean validId(String id){
        return id.matches("(?i)[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}");
    }
    static JSONObject get(String token,String path)throws Exception{
        if(!token.matches("[A-Za-z0-9._~-]{16,2048}"))throw new Failure(401);
        HttpsURLConnection conn=(HttpsURLConnection)new URL("https://api.smartthings.com/v1/devices"+path).openConnection();
        try{
            conn.setInstanceFollowRedirects(false);conn.setUseCaches(false);
            conn.setConnectTimeout(6000);conn.setReadTimeout(7000);
            conn.setRequestProperty("Authorization","Bearer "+token);
            conn.setRequestProperty("Accept","application/json");
            int code=conn.getResponseCode();
            if(code!=200)throw new Failure(code);
            try(InputStream in=conn.getInputStream()){
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                byte[] buffer=new byte[4096];int n;
                while((n=in.read(buffer))!=-1){
                    if(bytes.size()+n>2097152)throw new IOException();
                    bytes.write(buffer,0,n);
                }
                return new JSONObject(bytes.toString("UTF-8"));
            }
        }finally{conn.disconnect();}
    }
    static Map<String,String> candidates(JSONObject response)throws Exception{
        Map<String,String> choices=new LinkedHashMap<>();
        JSONArray items=response.getJSONArray("items");
        for(int i=0;i<items.length();i++){
            JSONObject device=items.getJSONObject(i);
            String id=device.optString("deviceId","");
            if(!validId(id))continue;
            JSONArray components=device.optJSONArray("components");
            if(components==null)continue;
            for(int j=0;j<components.length();j++){
                JSONObject main=components.getJSONObject(j);
                if(!"main".equals(main.optString("id")))continue;
                JSONArray caps=main.optJSONArray("capabilities");
                if(caps==null)continue;
                for(int k=0;k<caps.length();k++){
                    String cap=caps.getJSONObject(k).optString("id");
                    if(cap.startsWith("robotCleaner")||cap.startsWith("samsungce.robotCleaner"))
                        choices.put(id,device.optString("label",device.optString("name","Robot"))+" · "+id.substring(0,4));
                }
            }
        }
        return choices;
    }
    static String field(JSONObject main,String name,boolean battery){
        JSONObject cap=main.optJSONObject(name);
        JSONObject attr=cap==null?null:cap.optJSONObject(name);
        if(attr==null||attr.isNull("value"))return "";
        Object value=attr.opt("value");
        String s=String.valueOf(value);
        if(battery){
            if(!(value instanceof Number)||!s.matches("[0-9]{1,3}")||Integer.parseInt(s)>100)return "";
            s+="%";
        }else if(!(value instanceof String)||!s.matches("[a-zA-Z0-9_-]{1,50}"))return "";
        String stamp=attr.optString("timestamp","");
        return name+"   "+s+(stamp.matches("[0-9T:.Z+-]{10,35}")?"\n"+stamp:"");
    }
    static String status(JSONObject response)throws Exception{
        JSONObject main=response.getJSONObject("components").getJSONObject("main");
        List<String> rows=new ArrayList<>();
        for(String name:new String[]{"battery","robotCleanerMovement","robotCleanerCleaningMode","operationalState"}){
            String value=field(main,name,name.equals("battery"));
            if(!value.isEmpty())rows.add(value);
        }
        return String.join("\n\n",rows);
    }
    static int delay(int failures){return Math.min(120,15<<Math.min(3,Math.max(0,failures)));}
    static int retry(int code,int failures){
        if(code==429)return 120;
        return code==0||code>=500?delay(failures+1):0;
    }
    // No outbound command transport until the physical model is validated.
    enum Control { CLEAN, PAUSE, HOME }
    static boolean canSend(Control control){return false;}
}
