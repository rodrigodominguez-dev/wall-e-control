package dev.reviva.robot;
import android.app.AlertDialog;
import android.widget.EditText;
import android.content.Intent;
import android.net.Uri;
import java.net.URL;
import java.security.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

/** Configure only after registration and deployment. No client credentials on device. */
final class OAuth {
    static final String ORIGIN="";
    static boolean configured(){return ORIGIN.matches("https://[a-z0-9.-]+");}
    static boolean session(String ref){return ref!=null&&ref.matches("oauth:[a-f0-9]{64}");}
    static String hex(byte[] bytes){
        StringBuilder b=new StringBuilder();
        for(byte v:bytes)b.append(Integer.toHexString(256+(v&255)).substring(1));
        return b.toString();
    }
    static String hash(String s)throws Exception{
        return hex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    }
    static JSONObject post(String path,JSONObject fields)throws Exception{
        if(!configured())throw new IOException();
        HttpsURLConnection c=(HttpsURLConnection)new URL(ORIGIN+path).openConnection();
        try{
            c.setUseCaches(false);c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(5000);c.setReadTimeout(11000);c.setRequestMethod("POST");c.setDoOutput(true);
            c.setRequestProperty("Content-Type","application/json");
            byte[] bytes=fields.toString().getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(bytes.length);
            try(OutputStream out=c.getOutputStream()){out.write(bytes);}
            int status=c.getResponseCode();
            if(status!=200)throw new Cloud.Failure(status);
            try(InputStream in=c.getInputStream()){
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                byte[] temp=new byte[1024];int n;
                while((n=in.read(temp))!=-1){if(out.size()+n>16384)throw new IOException();out.write(temp,0,n);}
                return new JSONObject(out.toString("UTF-8"));
            }
        }finally{c.disconnect();}
    }
    private static String owner,cached;
    private static long deadline;
    static synchronized String access(String ref,boolean rejected)throws Exception{
        if(!session(ref))throw new IOException();
        if(!rejected&&ref.equals(owner)&&System.nanoTime()<deadline)return cached;
        JSONObject req=new JSONObject().put("session",ref.substring(6));
        if(rejected&&ref.equals(owner)&&cached!=null)req.put("rejected",hash(cached));
        clear();
        JSONObject response=post("/access",req);
        String value=response.getString("access");
        if(!value.matches("[a-zA-Z0-9._~-]{16,4096}"))throw new IOException();
        deadline=System.nanoTime()+Math.max(0,Math.min(1800,response.getLong("ttl")-120))*1000000000L;
        owner=ref;cached=value;return value;
    }
    static synchronized void clear(){owner=cached=null;deadline=0;}
    static void disconnect(String ref)throws Exception{
        if(session(ref))post("/disconnect",new JSONObject().put("session",ref.substring(6)));
    }
    static void begin(Panel p){
        Main a=p.a;
        if(!configured())return;
        try{
            byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);
            String verifier=hex(bytes);
            EditText pin=a.secret(new android.widget.LinearLayout(a),"Código de uso único");
            ((android.view.ViewGroup)pin.getParent()).removeView(pin);
            AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Samsung / SmartThings")
              .setMessage("Após autorizar no navegador, insira o código de 8 dígitos aqui. Nunca digite sua senha neste aplicativo.")
              .setView(pin).setNegativeButton(android.R.string.cancel,null)
              .setPositiveButton("OK",(d,i)->{
                String proof=pin.getText().toString().trim();pin.setText("");
                int ticket=p.epoch;
                p.executor.execute(()->{
                    try{
                        String ref="oauth:"+post("/claim",new JSONObject().put("verifier",verifier).put("pin",proof)).getString("session");
                        if(!session(ref))throw new IOException();
                        p.ui(ticket,()->p.connect(ref,true));
                    }catch(Exception e){p.ui(ticket,()->p.message("Autorização não concluída. Tente novamente."));}
                });
              }).create();
            dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);dialog.show();
            a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(ORIGIN+"/start?challenge="+hash(verifier))));
        }catch(Exception e){p.message("Navegador indisponível.");}
    }
}
