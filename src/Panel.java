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
    Profile profile;
    String pat;
    Reading latest,baseline;
    long requested,backoff;
    boolean pending;
    int polls;
    String health="—";
    boolean active(){return profile!=null;}
    String t(String p,String e,String s){return a.t(p,e,s);}
    volatile int epoch;
    Panel(Main a){
        this.a=a;
        LinearLayout card=a.box(a.root);
        a.line(card,"SmartThings   /   "+a.t("Nuvem","Cloud","Nube"),20,a.ink);
        output=a.line(card,a.t("Opcional · requer o robô já vinculado e um token de leitura Samsung.","Optional · requires a linked robot and Samsung read token.","Opcional · requiere el robot vinculado y un token de lectura Samsung."),15,a.muted);
        link=a.button(card,a.t("Consultar SmartThings","Read SmartThings","Consultar SmartThings"));
        link.setOnClickListener(v->prompt());
        Button portal=a.ui.secondary(card,"Samsung");
        portal.setText(a.t("Gerar token no site da Samsung","Open Samsung token page","Crear token en Samsung"));
        portal.setOnClickListener(v->{
            try{a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://account.smartthings.com/tokens")));}
            catch(android.content.ActivityNotFoundException e){output.setText("https://account.smartthings.com/tokens");}
        });
        
        stop=a.ui.secondary(card,"");stop.setText(a.t("Parar consultas","Stop polling","Detener consultas"));
        stop.setOnClickListener(v->pause());stop.setVisibility(View.GONE);
        Button erase=a.ui.secondary(card,"");erase.setText(a.t("Apagar credenciais salvas","Forget credentials","Borrar credenciales"));
        erase.setOnClickListener(v->{
            a.stopLocal();pause();a.state.setText(t("Sessão encerrada","Session closed","Sesión cerrada"));
            output.setText(a.vault.clear()?a.t("Credenciais removidas","Credentials removed","Credenciales eliminadas"):a.t("Falha ao apagar","Removal failed","Error al borrar"));
        });
    }
    void pause(){
        epoch++;timer.removeCallbacksAndMessages(null);
        profile=null;pat=null;latest=null;baseline=null;pending=false;polls=0;health="—";
        a.ui.update.setText(t("Atualizar agora","Refresh now","Actualizar ahora"));
        a.ui.update.setEnabled(true);a.ui.capabilities.setText("");
        a.ui.water.setText(t("Água · suporte não confirmado","Water · support unconfirmed","Agua · sin confirmar"));
        a.ui.clear(t("Sessão pausada · toque para consultar","Paused · tap to connect","En pausa · toca para conectar"));
        if(stop.getVisibility()==View.VISIBLE)output.setText(a.t("Consultas pausadas","Polling paused","Consultas pausadas"));
        stop.setVisibility(View.GONE);link.setEnabled(true);
    }
    void prompt(){
        LinearLayout f=new LinearLayout(a);f.setOrientation(1);f.setPadding(32,0,32,0);
        EditText input=a.secret(f,"SmartThings PAT");
        CheckBox remember=new CheckBox(a);
        remember.setText(a.t("Salvar no dispositivo","Save on device","Guardar en el dispositivo"));f.addView(remember);
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle("SmartThings")
          .setMessage(a.t("Use o token pessoal da Samsung com leitura de dispositivos. Para solicitar atualização, a Samsung pode exigir também execução. Não use senha ou Token V3.","Use a personal device-read token. Sent only to SmartThings. No passwords or V3 tokens.","Usa un token personal de lectura. Solo se envía a SmartThings. No uses contraseña ni token V3."))
          .setView(f).setNegativeButton(android.R.string.cancel,null)
          .setPositiveButton("OK",(d,i)->{String pat=input.getText().toString().trim();input.setText("");connect(pat,remember.isChecked());});
        if(a.vault.has("cloud"))b.setNeutralButton(a.t("Usar salvo","Use saved","Usar guardado"),(d,i)->connect(null,false));
        AlertDialog dialog=b.create();dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.show();
    }
    void ui(int id,Runnable r){a.runOnUiThread(()->{if(id==epoch&&!a.isDestroyed())r.run();});}
    void connect(String pat,boolean save){
        int id=++epoch;timer.removeCallbacksAndMessages(null);pending=false;baseline=null;profile=null;this.pat=null;latest=null;health="—";polls=0;
        a.ui.update.setEnabled(false);a.ui.clear("SmartThings …");
        link.setEnabled(false);stop.setVisibility(View.VISIBLE);output.setText("SmartThings …");
        executor.execute(()->{
            try{
                String token=pat!=null?pat:new String(a.vault.load("cloud"),StandardCharsets.UTF_8);
                org.json.JSONObject list=Cloud.get(token,"?max=200");
                Map<String,String> devices=Cloud.candidates(list);
                Map<String,Profile> profiles=new HashMap<>();
                org.json.JSONArray rows=list.getJSONArray("items");
                for(int k=0;k<rows.length();k++){
                    org.json.JSONObject row=rows.getJSONObject(k);
                    if(devices.containsKey(row.optString("deviceId")))profiles.put(row.getString("deviceId"),new Profile(row));
                }
                if(devices.isEmpty()){ui(id,()->{pause();message(a.t("Nenhum aspirador compatível na resposta","No supported vacuum in response","Sin aspiradoras compatibles en la respuesta"));});return;}
                ui(id,()->new AlertDialog.Builder(a).setTitle("SmartThings")
                    .setItems(devices.values().toArray(new String[0]),(dialog,n)->{
                        if(id!=epoch)return;
                        profile=profiles.get(new ArrayList<>(devices.keySet()).get(n));this.pat=token;
                        a.ui.select(0);
                        if(profile.capabilities.contains("robotCleanerWaterLevel"))a.ui.water.setText(t("Água · declarada, controle bloqueado","Water · reported, controls locked","Agua · declarada, control bloqueado"));
                        a.ui.capabilities.setText(t("Recursos declarados pelo SmartThings","Reported capabilities","Funciones declaradas")+"\n"+String.join(" · ",profile.capabilities));
                        poll(id,token,profile.id,save,0);
                    }).setOnCancelListener(d->pause()).show());
            }catch(Exception e){ui(id,()->{pause();message(error(e));});}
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
    void message(String text){output.setText(text);a.ui.feedback.setText(text);}
    void manual(){
        if(profile==null){a.ui.select(4);prompt();return;}
        long now=SystemClock.elapsedRealtime();
        if(now<backoff){message(t("Aguarde a próxima tentativa.","Wait for retry.","Espera el reintento."));return;}
        int id=epoch;
        if(!profile.refreshable()||now-requested<60000&&requested!=0){
            timer.removeCallbacksAndMessages(null);poll(id,pat,profile.id,false,0);return;
        }
        new AlertDialog.Builder(a).setTitle(profile.label)
          .setMessage(t("Solicitar novos dados ao SmartThings? Requer permissão de execução. Aceitar o pedido não garante uma nova leitura.","Request new data? Execution permission is required. Acceptance does not guarantee fresh readings.","¿Solicitar datos nuevos? Requiere permiso de ejecución y no garantiza datos nuevos."))
          .setNegativeButton(android.R.string.cancel,null)
          .setNeutralButton(t("Só consultar","Read only","Solo leer"),(d,i)->{
              if(id==epoch){timer.removeCallbacksAndMessages(null);poll(id,pat,profile.id,false,0);}
          })
          .setPositiveButton(t("Solicitar","Request","Solicitar"),(d,i)->{
              if(id!=epoch||pending||SystemClock.elapsedRealtime()<backoff)return;
              timer.removeCallbacksAndMessages(null);
              pending=true;a.ui.update.setEnabled(false);
              Profile chosen=profile;String token=pat;requested=SystemClock.elapsedRealtime();
              baseline=latest;
              message(t("Enviando solicitação…","Sending request…","Enviando solicitud…"));
              executor.execute(()->{
                  if(id!=epoch)return;
                  try{
                      boolean ok=Cloud.refresh(token,chosen);
                      ui(id,()->{
                          pending=false;
                          if(!ok)baseline=null;
                          message(ok?t("Pedido aceito · aguardando registros","Accepted · waiting for reports","Aceptado · esperando registros"):t("Pedido sem confirmação","Request unconfirmed","Solicitud sin confirmar"));
                          timer.postDelayed(()->poll(id,token,chosen.id,false,0),4000);
                      });
                  }catch(Exception e){
                      ui(id,()->{
                          pending=false;baseline=null;
                          int code=e instanceof Cloud.Failure?((Cloud.Failure)e).code:0;
                          String reason=code==403?t("Sem permissão de execução. A leitura continua.","Execution denied. Reading continues.","Sin permiso de ejecución. Continúa la lectura."):t("Pedido falhou · ","Request failed · ","Error de solicitud · ")+error(e);
                          message(reason);
                          if(code==429)backoff=SystemClock.elapsedRealtime()+120000;
                          timer.postDelayed(()->poll(id,token,chosen.id,false,0),code==429?120000:15000);
                      });
                  }
              });
          }).show();
    }
    void poll(int id,String token,String device,boolean save,int failures){
        if(epoch!=id||!Cloud.validId(device)||pending)return;
        pending=true;a.ui.update.setEnabled(false);
        Profile chosen=profile;
        boolean checkHealth=polls++%4==0;
        executor.execute(()->{
            if(id!=epoch)return;
            try{
                String connectivity=null;
                if(checkHealth){
                    try{connectivity=Cloud.get(token,"/"+device+"/health").optString("state","UNKNOWN");}
                    catch(Cloud.Failure ex){if(ex.code==429||ex.code==401)throw ex;connectivity="UNKNOWN";}
                    catch(Exception ignored){connectivity="UNKNOWN";}
                }
                String healthResult=connectivity;
                if(id!=epoch)return;
                Reading data=new Reading(Cloud.get(token,"/"+device+"/status"),java.time.Instant.now());
                boolean saved=true;
                if(save){
                    byte[] bytes=token.getBytes(StandardCharsets.UTF_8);
                    try{synchronized(a.vault){if(epoch==id)a.vault.save("cloud",bytes);}}
                    catch(Exception ex){saved=false;}finally{Arrays.fill(bytes,(byte)0);}
                }
                boolean stored=saved;
                ui(id,()->{
                    pending=false;backoff=0;latest=data;
                    if(healthResult!=null)health=healthResult.equals("ONLINE")?t("Online","Online","En línea"):healthResult.equals("OFFLINE")?t("Offline","Offline","Sin conexión"):t("Conexão incerta","Unknown health","Conexión incierta");
                    if(data.items.isEmpty())a.ui.clear(t("Sem dados reconhecidos","No supported data","Sin datos reconocidos"));
                    else a.ui.render(data,health,chosen.label);
                    a.ui.update.setEnabled(true);
                    a.ui.update.setText(chosen.refreshable()&&(requested==0||SystemClock.elapsedRealtime()-requested>=60000)?t("Atualizar agora","Refresh now","Actualizar ahora"):t("Consultar servidor","Read server","Consultar servidor"));
                    String msg=chosen.refreshable()?t("Atualização disponível · consulta a cada 15 s","Refresh available · polling every 15 s","Actualización disponible · consulta cada 15 s"):t("Sem refresh declarado · consulta ao servidor a cada 15 s","No refresh advertised · polling every 15 s","Sin refresh · consulta cada 15 s");
                    if(baseline!=null){
                        boolean newer=data.advanced(baseline);
                        msg=newer?t("Há registros mais recentes.","Newer reports received.","Hay registros más recientes."):t("Pedido aceito, sem registros mais recentes.","Accepted, no newer reports.","Aceptado, sin datos nuevos.");
                        if(newer||SystemClock.elapsedRealtime()-requested>=60000)baseline=null;
                    }
                    if(!stored)msg=t("Token não salvo","Token not saved","Token no guardado");
                    if(data.items.isEmpty())msg=t("Sem atributos reconhecidos","No known attributes","Sin atributos reconocidos");
                    message(msg);
                    timer.postDelayed(()->poll(id,token,device,false,0),15000);
                });
            }catch(Exception e){
                int code=e instanceof Cloud.Failure?((Cloud.Failure)e).code:0;
                ui(id,()->{
                    pending=false;
                    int wait=Cloud.retry(code,failures);
                    if(wait==0){pause();message(error(e));return;}
                    String msg=error(e)+" · ↻ "+wait+" s";a.ui.clear(msg);message(msg);
                    backoff=SystemClock.elapsedRealtime()+wait*1000L;
                    timer.postDelayed(()->poll(id,token,device,save,failures+1),wait*1000L);
                });
            }
        });
    }
}
