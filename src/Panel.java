package dev.reviva.robot;
import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;

final class Panel {
    final Main a;
    final Handler timer=new Handler(Looper.getMainLooper());
    final ExecutorService executor=Executors.newSingleThreadExecutor();
    final TextView output;
    final Button link,stop;
    volatile int epoch;
    Panel(Main a){
        this.a=a;
        LinearLayout card=a.box(a.root);
        a.line(card,"SmartThings   /   "+a.t("Leitura","Read only","Lectura"),20,a.ink);
        output=a.line(card,a.t("Opcional · requer o robô já vinculado e um token de leitura Samsung.","Optional · requires a linked robot and Samsung read token.","Opcional · requiere el robot vinculado y un token de lectura Samsung."),15,a.muted);
        link=a.button(card,a.t("Consultar SmartThings","Read SmartThings","Consultar SmartThings"));
        link.setOnClickListener(v->prompt());
        Button portal=new Button(a);
        portal.setText(a.t("Gerar token no site da Samsung","Open Samsung token page","Crear token en Samsung"));
        portal.setOnClickListener(v->{
            try{a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://account.smartthings.com/tokens")));}
            catch(android.content.ActivityNotFoundException e){output.setText("https://account.smartthings.com/tokens");}
        });
        card.addView(portal,-1,-2);
        stop=new Button(a);stop.setText(a.t("Parar consultas","Stop polling","Detener consultas"));
        stop.setOnClickListener(v->pause());card.addView(stop,-1,-2);stop.setVisibility(View.GONE);
        Button erase=new Button(a);erase.setText(a.t("Apagar credenciais salvas","Forget credentials","Borrar credenciales"));
        erase.setOnClickListener(v->{
            a.stopLocal();pause();
            output.setText(a.vault.clear()?a.t("Credenciais removidas","Credentials removed","Credenciales eliminadas"):a.t("Falha ao apagar","Removal failed","Error al borrar"));
        });card.addView(erase,-1,-2);
    }
    void pause(){
        epoch++;timer.removeCallbacksAndMessages(null);
        if(stop.getVisibility()==View.VISIBLE)output.setText(a.t("Consultas pausadas","Polling paused","Consultas pausadas"));
        stop.setVisibility(View.GONE);link.setEnabled(true);
    }
    void prompt(){
        LinearLayout f=new LinearLayout(a);f.setOrientation(1);f.setPadding(32,0,32,0);
        EditText input=a.secret(f,"SmartThings PAT");
        CheckBox remember=new CheckBox(a);
        remember.setText(a.t("Salvar no dispositivo","Save on device","Guardar en el dispositivo"));f.addView(remember);
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle("SmartThings")
          .setMessage(a.t("Use um token pessoal com leitura de dispositivos. Envio apenas à API SmartThings. Não use senha ou Token V3.","Use a personal device-read token. Sent only to SmartThings. No passwords or V3 tokens.","Usa un token personal de lectura. Solo se envía a SmartThings. No uses contraseña ni token V3."))
          .setView(f).setNegativeButton(android.R.string.cancel,null)
          .setPositiveButton("OK",(d,i)->{String pat=input.getText().toString().trim();input.setText("");connect(pat,remember.isChecked());});
        if(a.vault.has("cloud"))b.setNeutralButton(a.t("Usar salvo","Use saved","Usar guardado"),(d,i)->connect(null,false));
        AlertDialog dialog=b.create();dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.show();
    }
    void ui(int id,Runnable r){a.runOnUiThread(()->{if(id==epoch&&!a.isDestroyed())r.run();});}
    void connect(String pat,boolean save){
        int id=++epoch;
        link.setEnabled(false);stop.setVisibility(View.VISIBLE);output.setText("SmartThings …");
        executor.execute(()->{
            try{
                String token=pat!=null?pat:new String(a.vault.load("cloud"),StandardCharsets.UTF_8);
                Map<String,String> devices=Cloud.candidates(Cloud.get(token,"?max=200"));
                if(devices.isEmpty()){ui(id,()->{pause();output.setText(a.t("Nenhum aspirador compatível na resposta","No supported vacuum in response","Sin aspiradoras compatibles en la respuesta"));});return;}
                ui(id,()->new AlertDialog.Builder(a).setTitle("SmartThings")
                    .setItems(devices.values().toArray(new String[0]),(dialog,n)->{
                        if(id==epoch)poll(id,token,new ArrayList<>(devices.keySet()).get(n),save,0);
                    }).setOnCancelListener(d->pause()).show());
            }catch(Exception e){ui(id,()->{pause();output.setText(error(e));});}
        });
    }
    String error(Exception e){
        if(e instanceof Cloud.Failure){
            int code=((Cloud.Failure)e).code;
            if(code==401)return a.t("Token inválido ou vencido","Invalid or expired token","Token inválido o vencido");
            if(code==403)return a.t("Sem permissão de leitura","Missing read permission","Sin permiso de lectura");
            return "SmartThings · HTTP "+code;
        }
        return a.t("Falha de leitura","Read failed","Error de lectura");
    }
    void poll(int id,String token,String device,boolean save,int failures){
        if(epoch!=id||!Cloud.validId(device))return;
        executor.execute(()->{
            if(id!=epoch)return;
            try{
                String text=Cloud.status(Cloud.get(token,"/"+device+"/status"));
                if(text.isEmpty()){ui(id,()->{pause();output.setText(a.t("Sem atributos reconhecidos","No recognized attributes","Sin atributos reconocidos"));});return;}
                boolean saved=true;
                if(save){
                    byte[] bytes=token.getBytes(StandardCharsets.UTF_8);
                    try{synchronized(a.vault){if(epoch==id)a.vault.save("cloud",bytes);}}
                    catch(Exception ex){saved=false;}finally{Arrays.fill(bytes,(byte)0);}
                }
                String title=saved?"SmartThings · 15 s":a.t("Token não salvo","Token not saved","Token no guardado");
                ui(id,()->{
                    output.setText(title+"\n\n"+text);
                    timer.postDelayed(()->poll(id,token,device,false,0),15000);
                });
            }catch(Exception e){
                int code=e instanceof Cloud.Failure?((Cloud.Failure)e).code:0;
                ui(id,()->{
                    int wait=Cloud.retry(code,failures);
                    if(wait==0){pause();output.setText(error(e));return;}
                    output.setText(error(e)+" · ↻ "+wait+" s");
                    timer.postDelayed(()->poll(id,token,device,save,failures+1),wait*1000L);
                });
            }
        });
    }
}
