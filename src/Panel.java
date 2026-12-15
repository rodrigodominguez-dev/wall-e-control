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
    final CheckBox monitor;
    String healthCode="UNKNOWN";
    final Session life=new Session();
    final android.content.SharedPreferences prefs;
    final android.net.ConnectivityManager cm;
    final Handler events=new Handler(Looper.getMainLooper());
    android.net.Network network;
    boolean watching,wantSave;
    long lastHealth,lastScan;
    final android.net.ConnectivityManager.NetworkCallback callback=new android.net.ConnectivityManager.NetworkCallback(){
        public void onAvailable(android.net.Network n){changed();}
        public void onLost(android.net.Network n){changed();}
        public void onCapabilitiesChanged(android.net.Network n,android.net.NetworkCapabilities c){changed();}
    };
    void changed(){
        events.post(()->{
            if(!life.visible)return;
            events.removeCallbacks(recheck);
            events.postDelayed(recheck,800);
        });
    }
    final Runnable recheck=()->checkNetwork(false);
    void enter(){
        Monitor.inApp=true;life.visible=true;
        if(!watching)try{cm.registerDefaultNetworkCallback(callback);watching=true;}catch(RuntimeException ignored){}
        if(prefs.getBoolean("expired",false)){life.online=cm.getActiveNetwork()!=null;expired();return;}
        life.remembered=a.vault.has("resume");
        life.paused=prefs.getBoolean("paused",false);
        if(life.remembered&&!life.paused&&prefs.getBoolean("background",false))Monitor.configure(a,true);
        checkNetwork(true);
    }
    void leave(){
        life.stop();Monitor.inApp=false;
        if(watching){try{cm.unregisterNetworkCallback(callback);}catch(RuntimeException ignored){}watching=false;}
        epoch++;events.removeCallbacksAndMessages(null);timer.removeCallbacksAndMessages(null);pending=false;busy(false);
        if(!active()){link.setEnabled(true);stop.setVisibility(View.GONE);}
    }
    void busy(boolean value){
        a.ui.loading.setVisibility(value?View.VISIBLE:View.INVISIBLE);
        a.ui.update.setEnabled(!value);
        a.ui.actions(value||!life.visible||!life.online?null:profile,latest,"ONLINE".equals(healthCode)&&SystemClock.elapsedRealtime()-lastHealth<90000);
    }
    void checkNetwork(boolean entering){
        if(!life.visible)return;
        android.net.Network n=cm.getActiveNetwork();
        android.net.NetworkCapabilities c=n==null?null:cm.getNetworkCapabilities(n);
        boolean ok=c!=null&&c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)&&c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        boolean switched=!Objects.equals(n,network)||ok!=life.online;
        if(!entering&&!switched){if(!ok&&!watching)events.postDelayed(recheck,15000);return;}
        boolean moved=!Objects.equals(n,network);network=n;life.online=ok;
        if(moved&&!entering&&a.current!=null)a.stopLocal();
        if(!active()&&!life.remembered&&(moved||lastScan==0||SystemClock.elapsedRealtime()-lastScan>60000)&&a.ui.pref.getBoolean("localSearch",false)&&c!=null&&c.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)&&(moved||entering)&&a.scan.isEnabled()){lastScan=SystemClock.elapsedRealtime();a.start();}
        if(!active()&&!life.remembered)return;
        epoch++;timer.removeCallbacksAndMessages(null);pending=false;busy(false);
        if(!ok||switched){health="-";healthCode="UNKNOWN";a.ui.actions(profile,latest,false);}
        if(life.paused)return;
        if(!ok){
            a.ui.source.setText(t("Celular sem internet","Phone offline","Teléfono sin internet"));
            message(t("Aguardando rede · últimos dados em cache","Waiting for network · cached data","Esperando red · datos guardados"));
            events.postDelayed(recheck,15000);return;
        }
        if(switched)polls=0;
        resume(switched);
    }
    void resume(boolean changed){
        long now=SystemClock.elapsedRealtime();
        life.retryAt=backoff;
        switch(life.resume(now,changed)){
            case LOGIN:message(t("Renove o token nos ajustes","Renew token in Settings","Renueva el token en Ajustes"));break;
            case RESTORE:restore();break;
            case POLL:poll(epoch,pat,profile.id,wantSave,0);break;
            case WAIT:
                if(life.online){
                    timer.removeCallbacksAndMessages(null);
                    timer.postDelayed(()->resume(false),Math.max(1000,Math.max(backoff-now,life.last+15000-now)));
                }
                break;
            default:break;
        }
    }
    void restore(){
        final int ticket=++epoch;
        busy(true);pending=true;link.setEnabled(false);stop.setVisibility(View.VISIBLE);
        message(t("Retomando a conexão…","Reconnecting…","Reconectando…"));
        executor.execute(()->{
            if(ticket!=epoch)return;
            try{
                org.json.JSONObject record=a.vault.readObject("resume");
                String token=record.getString("pat"),id=record.getString("device");
                if(!Cloud.validId(id))throw new IllegalStateException();
                if(a.vault.has("last"))try{
                    org.json.JSONObject cached=a.vault.readObject("last");
                    if(id.equals(cached.getString("device"))){
                        Reading r=new Reading(cached.getJSONObject("data"),java.time.Instant.ofEpochMilli(cached.getLong("time")));
                        ui(ticket,()->a.ui.render(r,t("Cache","Cache","Caché"),record.optString("label","Robot")));
                    }
                }catch(Exception ignored){}
                org.json.JSONObject device=Cloud.get(token,"/"+id);
                Profile selected=new Profile(device);
                if(!selected.cleaner()||!selected.id.equals(id))throw new Cloud.Failure(404);
                ui(ticket,()->{pending=false;bind(selected,token,true);poll(ticket,token,id,false,0);});
            }catch(Exception e){ui(ticket,()->{
                pending=false;busy(false);
                if(e instanceof Cloud.Failure&&((Cloud.Failure)e).code==401){expired();return;}
                int wait=Cloud.retry(e instanceof Cloud.Failure?((Cloud.Failure)e).code:0,1);
                if(wait==0){pause();message(error(e));return;}
                message(error(e)+" · ↻ "+wait+" s");backoff=SystemClock.elapsedRealtime()+wait*1000L;
                timer.postDelayed(()->resume(false),wait*1000L);
            });}
        });
    }
    void bind(Profile selected,String token,boolean saved){
        profile=selected;pat=token;life.bind(saved);polls=0;
        link.setEnabled(false);stop.setVisibility(View.VISIBLE);
        a.ui.capabilities.setText(t("Recursos do SmartThings","SmartThings capabilities","Funciones de SmartThings")+"\n"+String.join(" · ",profile.capabilities));
    }
    void expired(){
        pause();life.reject();
        synchronized(Vault.class){a.vault.remove("resume","cloud","last");}
        prefs.edit().putBoolean("expired",true).putBoolean("background",false).apply();
        monitor.setChecked(false);Monitor.configure(a,false);
        a.ui.update.setText(t("Renovar acesso","Renew access","Renovar acceso"));
        message(t("Token vencido ou inválido. Gere outro na Samsung e conecte de novo.","Token expired or invalid. Renew it with Samsung.","Token vencido o inválido. Renuévalo en Samsung."));
    }
    void readOnly(){
        if(pending)return;
        if(!active()){manual();return;}
        if(!life.online||SystemClock.elapsedRealtime()<backoff)return;
        timer.removeCallbacksAndMessages(null);poll(epoch,pat,profile.id,wantSave,0);
    }
    void command(Cloud.Control action,String title){
        if(prefs.getBoolean("denied",false)||pending||!life.visible||!active()||!life.online||!Actions.allowed(profile,latest,"ONLINE".equals(healthCode),action,java.time.Instant.now()))return;
        final int ticket=epoch;
        final Profile selected=profile;
        final String token=pat;
        new AlertDialog.Builder(a).setTitle(title+" · "+selected.label)
          .setMessage(Actions.route(selected,action)+"\n"+t("O robô pode se mover. Confirme que a área está livre.","The robot may move. Check that the area is clear.","El robot puede moverse. Comprueba el área."))
          .setNegativeButton(android.R.string.cancel,null).setPositiveButton(t("Confirmar","Confirm","Confirmar"),(d,i)->{
              if(ticket!=epoch||pending||!life.visible||!life.online)return;
              timer.removeCallbacksAndMessages(null);pending=true;busy(true);
              executor.execute(()->{
                  try{
                      if(ticket!=epoch)return;
                      boolean online="ONLINE".equals(Cloud.get(token,"/"+selected.id+"/health").optString("state"));
                      Reading current=new Reading(Cloud.get(token,"/"+selected.id+"/status"),java.time.Instant.now());
                      String body=Actions.body(selected,current,online,action,java.time.Instant.now());
                      if(ticket!=epoch)return;
                      long now=System.currentTimeMillis();
                      long delta=now-prefs.getLong("commandAt",0);
                      if(delta>=0&&delta<15000)throw new IllegalStateException();
                      if(!prefs.edit().putLong("commandAt",now).commit())throw new IllegalStateException();
                      if(ticket!=epoch)return;
                      boolean sent=Cloud.execute(token,selected,body);
                      ui(ticket,()->{commandResult(ticket,sent?t("Pedido aceito. Verifique o robô.","Accepted. Check the robot.","Aceptado. Revisa el robot."):t("Sem confirmação","Unconfirmed","Sin confirmar"));
                          if(sent&&life.visible&&!a.isFinishing()){
                              new AlertDialog.Builder(a).setTitle(title)
                               .setMessage(t("A API aceitou o pedido. Você viu o robô executar a ação?","API accepted. Did you see the robot perform the action?","La API aceptó. ¿Viste la acción física?"))
                               .setPositiveButton(t("Sim","Yes","Sí"),(box,x)->a.ui.result.setText(title+" · "+t("Confirmado por você","Confirmed by you","Confirmado por ti")))
                               .setNegativeButton(t("Não","No","No"),(box,x)->a.ui.result.setText(title+" · "+t("Ação não observada","Not observed","Acción no observada")))
                               .setNeutralButton(t("Não sei","Unsure","No sé"),null).show();
                          }
                      });
                  }catch(Exception failure){ui(ticket,()->{
                      int code=failure instanceof Cloud.Failure?((Cloud.Failure)failure).code:0;
                      if(code==401){expired();return;}
                      if(code==403)prefs.edit().putBoolean("denied",true).apply();
                      commandResult(ticket,code==403?t("Sem permissão de execução","Execution denied","Sin permiso de ejecución"):t("Comando não confirmado. Verifique o robô.","Unconfirmed. Check the robot.","Sin confirmar. Revisa el robot."));
                  });}
              });
          }).show();
    }
    void commandResult(int id,String result){
        a.ui.result.setText(result);message(result);android.widget.Toast.makeText(a,result,android.widget.Toast.LENGTH_LONG).show();
        timer.postDelayed(()->{if(id==epoch){pending=false;readOnly();}},4000);
    }

    Panel(Main a){
        this.a=a;
        prefs=Monitor.settings(a);cm=a.getSystemService(android.net.ConnectivityManager.class);
        LinearLayout card=a.box(a.root);
        a.line(card,"SmartThings   /   "+a.t("Nuvem","Cloud","Nube"),20,a.ink);
        output=a.line(card,a.t("Opcional · requer o robô já vinculado e um token de leitura Samsung.","Optional · requires a linked robot and Samsung read token.","Opcional · requiere el robot vinculado y un token de lectura Samsung."),15,a.muted);
        link=a.button(card,a.t("Consultar SmartThings","Read SmartThings","Consultar SmartThings"));
        link.setOnClickListener(v->prompt());
        a.line(card,t("Para controlar, autorize leitura e execução no site da Samsung. Se tiver apenas leitura, pare as consultas e conecte um novo token.","Grant read and execute in Samsung. Stop polling to replace a read-only token.","Autoriza lectura y ejecución en Samsung. Detén las consultas para cambiar el token.")+"  r:devices:*  +  x:devices:*",14,a.muted);
        Button portal=a.ui.secondary(card,"Samsung");
        portal.setText(a.t("Gerar token no site da Samsung","Open Samsung token page","Crear token en Samsung"));
        portal.setOnClickListener(v->{
            try{a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://account.smartthings.com/tokens")));}
            catch(android.content.ActivityNotFoundException e){output.setText("https://account.smartthings.com/tokens");}
        });
        
        stop=a.ui.secondary(card,"");stop.setText(a.t("Parar consultas","Stop polling","Detener consultas"));
        stop.setOnClickListener(v->pause());stop.setVisibility(View.GONE);
        monitor=new CheckBox(a);
        monitor.setTextColor(a.ink);
        monitor.setText(t("Monitorar em segundo plano · rede sem franquia, cerca de 30 min","Background checks · unmetered, about 30 min","Segundo plano · red sin límite, unos 30 min"));
        monitor.setChecked(prefs.getBoolean("background",false));
        card.addView(monitor,-1,-2);
        monitor.setOnCheckedChangeListener((v,enabled)->{
            if(enabled&&(!a.vault.has("resume")||prefs.getBoolean("paused",false))){
                monitor.setChecked(false);output.setText(t("Conecte com Salvar no dispositivo primeiro.","Save a connection first.","Guarda una conexión primero."));return;
            }
            boolean ok=Monitor.configure(a,enabled);
            prefs.edit().putBoolean("background",enabled&&ok).apply();
            if(!ok){monitor.setChecked(false);output.setText(t("Agendamento indisponível","Scheduling unavailable","No disponible"));}
        });
        Alerts.controls(a,card);
        Button erase=a.ui.secondary(card,"");erase.setText(a.t("Apagar credenciais salvas","Forget credentials","Borrar credenciales"));
        erase.setOnClickListener(v->{
            a.stopLocal();pause();a.state.setText(t("Sessão encerrada","Session closed","Sesión cerrada"));
            synchronized(Vault.class){prefs.edit().clear().apply();}
            output.setText(a.vault.clear()?a.t("Credenciais removidas","Credentials removed","Credenciales eliminadas"):a.t("Falha ao apagar","Removal failed","Error al borrar"));
        });
    }
    void pause(){
        life.detach();prefs.edit().putBoolean("paused",true).putBoolean("background",false).apply();
        Monitor.configure(a,false);monitor.setChecked(false);wantSave=false;healthCode="UNKNOWN";
        epoch++;timer.removeCallbacksAndMessages(null);
        profile=null;pat=null;latest=null;baseline=null;pending=false;polls=0;health="—";
        a.ui.update.setText(t("Atualizar agora","Refresh now","Actualizar ahora"));
        busy(false);a.ui.capabilities.setText("");a.ui.result.setText("");
        a.ui.water.setText(t("Água · suporte não confirmado","Water · support unconfirmed","Agua · sin confirmar"));
        a.ui.clear(t("Sessão pausada · toque para consultar","Paused · tap to connect","En pausa · toca para conectar"));
        if(stop.getVisibility()==View.VISIBLE)output.setText(a.t("Consultas pausadas","Polling paused","Consultas pausadas"));
        stop.setVisibility(View.GONE);link.setEnabled(true);
    }
    void prompt(){
        LinearLayout f=new LinearLayout(a);f.setOrientation(1);f.setPadding(32,0,32,0);
        EditText input=a.secret(f,"SmartThings PAT");
        CheckBox remember=new CheckBox(a);
        remember.setChecked(a.vault.has("resume"));
        remember.setText(a.t("Salvar no dispositivo","Save on device","Guardar en el dispositivo"));f.addView(remember);
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle("SmartThings")
          .setMessage(a.t("Use o token pessoal da Samsung com leitura de dispositivos. Para solicitar atualização, a Samsung pode exigir também execução. Não use senha ou Token V3.","Use a personal device-read token. Sent only to SmartThings. No passwords or V3 tokens.","Usa un token personal de lectura. Solo se envía a SmartThings. No uses contraseña ni token V3."))
          .setView(f).setNegativeButton(android.R.string.cancel,null)
          .setPositiveButton("OK",(d,i)->{String pat=input.getText().toString().trim();input.setText("");connect(pat,remember.isChecked());});
        if(a.vault.has("cloud"))b.setNeutralButton(a.t("Usar salvo","Use saved","Usar guardado"),(d,i)->connect(null,true));
        AlertDialog dialog=b.create();dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.show();
    }
    void ui(int id,Runnable r){a.runOnUiThread(()->{if(id==epoch&&!a.isDestroyed())r.run();});}
    void connect(String pat,boolean save){
        wantSave=save;life.detach();life.paused=false;
        int id=++epoch;timer.removeCallbacksAndMessages(null);pending=false;baseline=null;profile=null;this.pat=null;latest=null;health="—";polls=0;
        busy(true);a.ui.clear("SmartThings …");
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
                ui(id,()->{
                    String previous="";
                    if(a.vault.has("selected"))try{previous=a.vault.readObject("selected").getString("device");}catch(Exception ignored){}
                    int position=new ArrayList<>(devices.keySet()).indexOf(previous);
                    new AlertDialog.Builder(a).setTitle("SmartThings")
                    .setSingleChoiceItems(devices.values().toArray(new String[0]),position,(dialog,n)->{
                        dialog.dismiss();
                        if(id!=epoch)return;
                        bind(profiles.get(new ArrayList<>(devices.keySet()).get(n)),token,save);
                        prefs.edit().putBoolean("denied",false).putBoolean("paused",false).putBoolean("expired",false).apply();
                        synchronized(Vault.class){a.vault.remove("resume","last","selected");if(!save)a.vault.remove("cloud");for(int j=0;j<4;j++)prefs.edit().remove("shown"+j).apply();}
                        a.ui.select(0);
                        if(profile.capabilities.contains("robotCleanerWaterLevel"))a.ui.water.setText(t("Água · declarada, controle bloqueado","Water · reported, controls locked","Agua · declarada, control bloqueado"));
                        a.ui.capabilities.setText(t("Recursos declarados pelo SmartThings","Reported capabilities","Funciones declaradas")+"\n"+String.join(" · ",profile.capabilities));
                        poll(id,token,profile.id,save,0);
                    }).setOnCancelListener(d->pause()).show();});
            }catch(Exception e){ui(id,()->{if(e instanceof Cloud.Failure&&((Cloud.Failure)e).code==401){expired();return;}pause();message(error(e));});}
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
        if(pending||!life.visible)return;
        if(active()&&!life.online){message(t("Aguardando internet","Waiting for internet","Esperando internet"));return;}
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
              pending=true;busy(true);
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
                          if(code==401){expired();return;}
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
        if(epoch!=id||!life.visible||!Cloud.validId(device)||pending)return;
        pending=true;busy(true);
        Profile chosen=profile;
        boolean checkHealth=polls++%4==0||SystemClock.elapsedRealtime()-lastHealth>=90000;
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
                if(save||!a.vault.has("selected")||wantSave){
                    try{synchronized(Vault.class){if(epoch==id){
                        org.json.JSONObject record=new org.json.JSONObject().put("device",device).put("label",chosen.label);
                        a.vault.writeObject("selected",record);
                        if(save||wantSave){
                            a.vault.writeObject("resume",record.put("pat",token));
                            byte[] bytes=token.getBytes(StandardCharsets.UTF_8);
                            try{a.vault.save("cloud",bytes);}finally{Arrays.fill(bytes,(byte)0);}
                        }
                    }}}catch(Exception ex){saved=false;}
                }
                boolean stored=saved;
                ui(id,()->{
                    pending=false;backoff=0;latest=data;wantSave=false;
                    life.last=SystemClock.elapsedRealtime();prefs.edit().putLong("checked",System.currentTimeMillis()).apply();
                    if(healthResult!=null){healthCode=healthResult;lastHealth=life.last;}
                    Alerts.check(a,data,healthResult);
                    if(healthResult!=null)health=healthResult.equals("ONLINE")?t("Online","Online","En línea"):healthResult.equals("OFFLINE")?t("Offline","Offline","Sin conexión"):t("Conexão incerta","Unknown health","Conexión incierta");
                    if(data.items.isEmpty())a.ui.clear(t("Sem dados reconhecidos","No supported data","Sin datos reconocidos"));
                    else a.ui.render(data,health,chosen.label);
                    busy(false);
                    a.ui.update.setText(chosen.refreshable()&&(requested==0||SystemClock.elapsedRealtime()-requested>=60000)?t("Atualizar agora","Refresh now","Actualizar ahora"):t("Consultar servidor","Read server","Consultar servidor"));
                    int interval=Session.nextSeconds("OFFLINE".equals(healthCode),data.newest()==null||data.newest().isBefore(data.fetched.minusSeconds(300)),baseline!=null);
                    if(cm.isActiveNetworkMetered()&&baseline==null)interval=Math.max(interval,90);
                    String msg=(chosen.refreshable()?t("Atualização disponível","Refresh available","Actualización disponible"):t("Somente consulta ao servidor","Server read only","Solo consulta al servidor"))+" · "+interval+" s";
                    if(baseline!=null){
                        boolean newer=data.advanced(baseline);
                        msg=newer?t("Há registros mais recentes.","Newer reports received.","Hay registros más recientes."):t("Pedido aceito, sem registros mais recentes.","Accepted, no newer reports.","Aceptado, sin datos nuevos.");
                        if(newer||SystemClock.elapsedRealtime()-requested>=60000)baseline=null;
                    }
                    if(!stored)msg=t("Token não salvo","Token not saved","Token no guardado");
                    if(data.items.isEmpty())msg=t("Sem atributos reconhecidos","No known attributes","Sin atributos reconocidos");
                    message(msg);
                    timer.postDelayed(()->poll(id,token,device,false,0),interval*1000L);
                });
            }catch(Exception e){
                int code=e instanceof Cloud.Failure?((Cloud.Failure)e).code:0;
                ui(id,()->{
                    pending=false;busy(false);
                    if(code==401){expired();return;}
                    int wait=Cloud.retry(code,failures);
                    if(wait==0){pause();message(error(e));return;}
                    String msg=error(e)+" · ↻ "+wait+" s";healthCode="UNKNOWN";a.ui.actions(profile,latest,false);a.ui.source.setText(t("Nuvem indisponível · cache","Cloud unavailable · cache","Nube no disponible · caché"));message(msg);
                    backoff=SystemClock.elapsedRealtime()+wait*1000L;
                    timer.postDelayed(()->poll(id,token,device,save,failures+1),wait*1000L);
                });
            }
        });
    }
}
