package dev.reviva.robot;
import java.net.*;
import java.util.*;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Cloud {
    static final class Failure extends IOException {
        final int code;
        final boolean renewed;
        Failure(int code){this(code,false);}
        Failure(int code,boolean renewed){this.code=code;this.renewed=renewed;}
    }
    static boolean validId(String id){
        return id.matches("(?i)[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}");
    }
    static JSONObject get(String token,String path)throws Exception{
        return request(token,path,null);
    }
    static JSONObject execute(String token,Profile profile,String body,int[] http)throws Exception{
        return request(token,"/"+profile.id+"/commands",body,http);
    }
    static boolean refresh(String token,Profile device)throws Exception{
        return Profile.accepted(request(token,"/"+device.id+"/commands",device.refreshBody()));
    }
    private static synchronized JSONObject request(String token,String path,String body,int... http)throws Exception{
        if(!OAuth.session(token))return once(token,path,body,http);
        String bearer=OAuth.access(token,false);
        try{return once(bearer,path,body,http);}
        catch(Failure failure){
            if(failure.code!=401)throw failure;
            // A rejected POST is never replayed. Only idempotent reads may retry.
            if(body!=null){OAuth.access(token,true);throw new Failure(401,true);}
            return once(OAuth.access(token,true),path,null,http);
        }
    }
    private static JSONObject once(String token,String path,String body,int... http)throws Exception{
        if(!token.matches("[A-Za-z0-9._~-]{16,4096}"))throw new Failure(401);
        HttpsURLConnection conn=(HttpsURLConnection)new URL("https://api.smartthings.com/v1/devices"+path).openConnection();
        try{
            conn.setInstanceFollowRedirects(false);conn.setUseCaches(false);
            conn.setConnectTimeout(6000);conn.setReadTimeout(7000);
            conn.setRequestProperty("Authorization","Bearer "+token);
            conn.setRequestProperty("Accept","application/json");
            conn.setRequestProperty("Cache-Control","no-cache");
            if(body!=null){
                byte[] json=body.getBytes("UTF-8");
                conn.setRequestMethod("POST");conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type","application/json");
                conn.setFixedLengthStreamingMode(json.length);
                try(OutputStream stream=conn.getOutputStream()){stream.write(json);}
            }
            int code=conn.getResponseCode();if(http.length>0)http[0]=code;
            if(code!=200&&!(body!=null&&code==202))throw new Failure(code);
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
    static int delay(int failures){return Math.min(120,15<<Math.min(3,Math.max(0,failures)));}
    static int retry(int code,int failures){
        if(code==429)return 120;
        return code==0||code>=500?delay(failures+1):0;
    }
    // Static capability names alone never authorize an operation.
    enum Control { CLEAN, PAUSE, HOME, STOP, DIRECTION, SUCTION, MODE, WATER }
    static boolean canSend(Control control){return false;}
}
