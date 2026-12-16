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
    int polls,reads;
    String refreshResult="NONE";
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
    volatile android.net.Network network;
    boolean watching,wantSave;
    long lastHealth,lastScan,watchUntil;
    Reading beforeAction;
    Cloud.Control watchingAction;
    int followReads;
    String lastEvidence="";
    void trace(String line){
        String log=prefs.getString("trace","")+"\n"+line;
        String[] rows=log.split("\n");
        prefs.edit().putString("trace",String.join("\n",Arrays.copyOfRange(rows,Math.max(0,rows.length-16),rows.length))).apply();
    }
    Reading beforeClean;java.time.Instant submittedAt;
    String cleanTelemetry="NONE";
    int afterCleanReads;
    final android.net.ConnectivityManager.NetworkCallback callback=new android.net.ConnectivityManager.NetworkCallback(){
        public void onAvailable(android.net.Network n){changed();}
        public void onLost(android.net.Network n){changed();}
        public void onCapabilitiesChanged(android.net.Network n,android.net.NetworkCapabilities c){changed();}
    };
    final Reachability reach=new Reachability();
    int retryIn;
    String statusCode="NONE";
    volatile boolean direct;
    Button quick;
    void resetCloud(){
        beforeAction=null;watchUntil=0;lastEvidence="";reach.reset();healthCode="UNKNOWN";lastHealth=0;health="-";retryIn=0;
    }
    String healthText(){
        if(!life.online)return t("Celular sem internet","Phone offline","Teléfono sin internet");
        if("CHECKING".equals(healthCode))return t("SmartThings indicou offline uma vez · verificando","One offline report · rechecking","Un aviso sin conexión · verificando");
        if("OFFLINE".equals(healthCode))return t("SmartThings indica offline · situação física desconhecida","SmartThings reported offline twice","SmartThings informó desconexión dos veces");
        if("ONLINE".equals(healthCode))return SystemClock.elapsedRealtime()-lastHealth<90000?t("Online no SmartThings","Online in SmartThings","En línea en SmartThings"):t("Atualize a conexão","Refresh connection","Actualiza la conexión");
        if("UNHEALTHY".equals(reach.last.raw))return t("SmartThings instável","Unstable SmartThings connection","SmartThings inestable");
        return t("Conexão à nuvem incerta","Cloud connection unknown","Conexión a la nube incierta")+" · "+reach.last.raw;
    }
    void updateHealth(Reachability.Sample sample){
        lastHealth=SystemClock.elapsedRealtime();
        reach.accept(sample,lastHealth,java.time.Instant.now());healthCode=reach.state;
        health=healthText();
    }
    void quickLabel(){
        quick.setText(direct?t("Desativar início com um toque","Disable one-tap start","Desactivar inicio con un toque"):
            t("Autorizar início com um toque","Allow one-tap start","Autorizar inicio con un toque"));
    }
    void toggle(){
        if(direct){a.vault.remove("quick");direct=false;quickLabel();busy(pending);return;}
        if(!active()){message(t("Conecte o SmartThings primeiro","Connect SmartThings first","Conecta SmartThings primero"));return;}
        Profile chosen=profile;
        new AlertDialog.Builder(a).setTitle(chosen.label)
          .setMessage(t("Confirmo que vi este robô iniciar pelo modo automático. Autorizo Iniciar sem outro aviso quando houver dados recentes e o robô estiver parado ou carregando. Confira a área antes de cada toque.","I saw this robot start in auto mode. Allow one-tap start with fresh idle or charging reports. Check the area before each tap.","Vi este robot iniciar en automático. Autorizo inicio con un toque con datos recientes en reposo o carga. Revisa la zona antes de tocar."))
          .setNegativeButton(android.R.string.cancel,null).setPositiveButton(t("Autorizar","Allow","Autorizar"),(d,w)->{
              if(chosen!=profile||!life.visible)return;
              try{a.vault.writeObject("quick",new org.json.JSONObject().put("device",chosen.id));direct=true;quickLabel();busy(pending);}
              catch(Exception ex){message(t("Falha ao salvar","Save failed","Error al guardar"));}
          }).show();
    }
    boolean directReady(Profile selected,Reading data,Cloud.Control action,java.time.Instant now){
        return direct&&selected==profile&&"ONLINE".equals(healthCode)&&SystemClock.elapsedRealtime()-lastHealth<90000&&
            Trial.directClean(selected,data,true,action,now);
    }
    void changed(){
        events.post(()->{
            if(!life.visible)return;
            events.removeCallbacks(recheck);
            events.postDelayed(recheck,800);
        });
    }
    final Runnable recheck=()->checkNetwork(false);
    void enter(){
        Monitor.inApp=true;life.visible=true;a.ui.result.setText(receipt());
        if(!watching)try{cm.registerDefaultNetworkCallback(callback);watching=true;}catch(RuntimeException ignored){}
        if(prefs.getBoolean("expired",false)){expired();checkNetwork(true);return;}
        life.remembered=a.vault.has("resume");
        life.paused=prefs.getBoolean("paused",false);
        if(life.remembered&&!life.paused&&prefs.getBoolean("background",false))Monitor.configure(a,true);
        checkNetwork(true);
    }
    void leave(){
        life.stop();a.ui.suspend();Monitor.inApp=false;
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
        if(switched&&consent!=null)consent.dismiss();
        if(moved&&!entering){a.stopLocal();a.results.removeAllViews();a.wifi.reset();}
        if((moved||lastScan==0||SystemClock.elapsedRealtime()-lastScan>60000)&&a.ui.pref.getBoolean("localSearch",true)&&c!=null&&c.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)&&(moved||entering)&&a.scan.isEnabled()){lastScan=SystemClock.elapsedRealtime();a.start();}
        if(!active()&&!life.remembered)return;
        epoch++;timer.removeCallbacksAndMessages(null);pending=false;busy(false);
        if(!ok||switched){a.ui.suspend();resetCloud();a.ui.actions(profile,latest,false);}
        if(life.paused)return;
        if(!ok){
            a.ui.source.setText(t("Celular sem internet","Phone offline","Teléfono sin internet"));
            message(t("Aguardando rede · últimos dados em cache","Waiting for network · cached data","Esperando red · datos guardados"));
            events.postDelayed(recheck,15000);return;
        }
        if(switched||entering)polls=0;
        if(entering&&!switched&&active()&&latest!=null&&"ONLINE".equals(healthCode))a.ui.render(latest,health,profile.label);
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
                        ui(ticket,()->{a.ui.render(r,t("Cache","Cache","Caché"),record.optString("label","Robot"));a.ui.suspend();});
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
        resetCloud();reach.events.clear();statusCode="NONE";direct=false;
        if(a.vault.has("quick"))try{direct=selected.id.equals(a.vault.readObject("quick").getString("device"));}catch(Exception ignored){}
        quickLabel();
        reads=0;watchUntil=0;beforeClean=null;cleanTelemetry="NONE";afterCleanReads=0;refreshResult="NONE";profile=selected;pat=token;life.bind(saved);polls=0;
        link.setEnabled(false);stop.setVisibility(View.VISIBLE);
        a.ui.capabilities.setText(t("Recursos do SmartThings","SmartThings capabilities","Funciones de SmartThings")+"\n"+String.join(" · ",profile.capabilities));
    }
    void expired(){
        pause();life.reject();
        // Keep encrypted credentials for an explicit retry. No automatic polls after HTTP 401.
        prefs.edit().putBoolean("expired",true).putBoolean("background",false).apply();
        monitor.setChecked(false);Monitor.configure(a,false);
        a.ui.update.setText(t("Renovar acesso","Renew access","Renovar acceso"));
        message(a.vault.has("cloud")?t("SmartThings recusou o acesso (401). Toque em Renovar acesso e Usar salvo. Se falhar novamente, renove o token.","SmartThings rejected access (401). Retry with Use saved or renew the token.","SmartThings rechazó el acceso (401). Prueba Usar guardado o renueva el token."):
          t("Acesso recusado (401). Insira um token válido em Renovar acesso. Para gerar outro, abra Ajustes → SmartThings.","Access rejected (401). Enter a valid token or open Settings → SmartThings.","Acceso rechazado (401). Introduce un token válido o abre Ajustes → SmartThings."));
    }
    void readOnly(){
        if(pending)return;
        if(!active()){manual();return;}
        if(!life.online||SystemClock.elapsedRealtime()<backoff)return;
        timer.removeCallbacksAndMessages(null);poll(epoch,pat,profile.id,wantSave,0);
    }
    volatile boolean focused;
    volatile int focusEpoch;
    AlertDialog consent;
    void foreground(boolean on){
        focused=on;
        if(!on){
            focusEpoch++;
            if(consent!=null)consent.dismiss();
        }
    }
    String label(Cloud.Control c){
        switch(c){
            case CLEAN:return t("Iniciar","Start","Iniciar");
            case HOME:return t("Base","Dock","Base");
            case PAUSE:return t("Pausar","Pause","Pausar");
            default:return t("Parar","Stop","Detener");
        }
    }
    java.time.Instant attendedStamp(){
        if(!active()||!life.online||!"OK".equals(statusCode)||prefs.getBoolean("denied",false))return null;
        return reach.attendedStamp(SystemClock.elapsedRealtime(),java.time.Instant.now());
    }
    boolean attendedClean(Cloud.Control action){
        return attendedStamp()!=null && Trial.cleanShortcut(profile,latest,true,action,java.time.Instant.now());
    }
    void trials(){
        if(!active()||pending||!life.online||(!"ONLINE".equals(healthCode)&&!attendedClean(Cloud.Control.CLEAN))||prefs.getBoolean("denied",false)){
            a.ui.result.setText(t("Verifique a conexão e a autorização. Aguarde a consulta.","Check access and connection. Wait for the current query.","Verifica el acceso y la conexión. Espera la consulta."));return;
        }
        LinearLayout box=new LinearLayout(a);box.setOrientation(1);
        box.setBackgroundColor(a.colorPanel);box.setPadding(a.dp(14),a.dp(8),a.dp(14),a.dp(12));
        ScrollView list=new ScrollView(a);list.addView(box);
        AlertDialog menu=new AlertDialog.Builder(a).setTitle(profile.label).setView(list).setNegativeButton(android.R.string.cancel,null).create();
        for(Cloud.Control c:new Cloud.Control[]{Cloud.Control.CLEAN,Cloud.Control.PAUSE,Cloud.Control.STOP,Cloud.Control.HOME}){
            Trial.Route route=Trial.route(profile,latest,"ONLINE".equals(healthCode)||attendedClean(c),c,java.time.Instant.now());
            Button b=a.button(box,label(c));
            b.setEnabled(route!=null);b.setAlpha(route==null?.4f:1f);
            if(route!=null)b.setOnClickListener(v->{menu.dismiss();confirm(c,label(c),true);});
            else a.line(box,c==Cloud.Control.PAUSE?t("Pausa indisponível. Parar encerra o ciclo.","Pause unavailable. Stop ends the cycle.","Pausa no disponible. Detener finaliza el ciclo."):t("Confira o estado, o horário e as capacidades.","Check state, time and capabilities.","Verifica estado, hora y capacidades."),13,a.muted);
        }
        consent=menu;menu.show();
    }
    void command(Cloud.Control action,String title){
        java.time.Instant now=java.time.Instant.now();
        boolean online="ONLINE".equals(healthCode)&&SystemClock.elapsedRealtime()-lastHealth<90000;
        boolean supervised=Trial.cleanShortcut(profile,latest,online,action,now)||attendedClean(action);
        if(!supervised&&!Actions.allowed(profile,latest,online,action,now)){
            if(!pending&&active()&&life.visible){
                message(t("Verificando estado. Toque novamente após a consulta.","Checking status. Tap again after refresh.","Verificando estado. Toca de nuevo tras la consulta."));
                readOnly();
            }
            return;
        }
        if(supervised&&directReady(profile,latest,action,now)){
            if(!focused||pending||!life.visible||!life.online||prefs.getBoolean("denied",false))return;
            final int ticket=epoch,focus=focusEpoch;final Profile chosen=profile;final String token=pat;
            final long agreed=SystemClock.elapsedRealtime();
            final String path=Trial.route(chosen,latest,true,action,now).label();
            timer.removeCallbacksAndMessages(null);pending=true;busy(true);
            message(t("Verificando antes de iniciar","Checking before start","Comprobando antes de iniciar"));
            executor.execute(()->send(ticket,focus,agreed,chosen,token,action,true,path,title,true,null));
        }else confirm(action,title,supervised);
    }
    void confirm(Cloud.Control action,String title,boolean supervised){
        if(!focused||prefs.getBoolean("denied",false)||pending||!life.visible||!active()||!life.online)return;
        final java.time.Instant exceptionStamp="ONLINE".equals(healthCode)?null:attendedStamp();
        if(!"ONLINE".equals(healthCode)&&(!supervised||!attendedClean(action)||exceptionStamp==null))return;
        Profile selected=profile;
        Trial.Route route=supervised?Trial.route(selected,latest,true,action,java.time.Instant.now()):null;
        if(supervised?route==null:!Actions.allowed(profile,latest,true,action,java.time.Instant.now()))return;
        int ticket=epoch,focus=focusEpoch;
        String token=pat;
        String path=supervised?route.label():Actions.route(selected,action);
        String condition=action==Cloud.Control.CLEAN?t("Robô parado e área livre","Robot stationary, area clear","Robot detenido y zona libre"):
            action==Cloud.Control.HOME?t("Robô fora da base e caminho livre","Robot off dock, path clear","Robot fuera de la base y camino libre"):
            action==Cloud.Control.STOP?t("Ciclo ativo. Parar pode encerrar a limpeza.","Active cycle. Stop may end cleaning.","Ciclo activo. Detener puede finalizar la limpieza."):
            t("Limpeza em andamento","Cleaning in progress","Limpieza en curso");
        LinearLayout form=new LinearLayout(a);form.setOrientation(1);form.setPadding(a.dp(18),0,a.dp(18),0);
        a.line(form,path,14,a.muted);
        if(exceptionStamp!=null)a.line(form,t("SmartThings indica offline desde ","SmartThings reports offline since ","SmartThings indica desconexión desde ")+Reading.date(exceptionStamp)+t(". O início pode atrasar ou falhar. Fique por perto e não repita.",". Start may be delayed or fail. Stay nearby and do not retry.",". Puede tardar o fallar. Quédate cerca y no repitas."),15,a.ink);
        else if(supervised)a.line(form,t("Estado possivelmente antigo. Confira pessoalmente.","State may be old. Check in person.","Datos posiblemente antiguos. Verifica en persona."),15,a.ink);
        CheckBox nearby=new CheckBox(a);nearby.setTextColor(a.ink);nearby.setText(t("Estou junto deste robô e confirmei","I am beside this robot and checked","Estoy junto a este robot y verifiqué")+" · "+condition);
        CheckBox access=new CheckBox(a);access.setTextColor(a.ink);access.setText(t("Autorizei execução na Samsung","I granted execution in Samsung","Autoricé ejecución en Samsung")+" (x:devices)");
        form.addView(nearby);form.addView(access);
        form.setBackgroundColor(a.colorPanel);
        long opened=SystemClock.elapsedRealtime();
        ScrollView fields=new ScrollView(a);fields.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(title+" · "+selected.label).setView(fields)
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(t("Enviar uma vez","Send once","Enviar una vez"),(d,i)->{
                if(!nearby.isChecked()||!access.isChecked()||!Trial.within(SystemClock.elapsedRealtime(),opened)||ticket!=epoch||focusEpoch!=focus||pending||!focused||!life.online||!life.visible||profile!=selected||prefs.getBoolean("denied",false))return;
                timer.removeCallbacksAndMessages(null);pending=true;busy(true);
                a.ui.result.setText(t("Comando solicitado · verificando dispositivo","Requested · verifying device","Solicitado · verificando dispositivo"));
                long agreed=SystemClock.elapsedRealtime();
                executor.execute(()->send(ticket,focus,agreed,selected,token,action,supervised,path,title,false,exceptionStamp));
            }).create();
        consent=dialog;dialog.show();
        Button yes=dialog.getButton(AlertDialog.BUTTON_POSITIVE);yes.setEnabled(false);
        CompoundButton.OnCheckedChangeListener toggle=(b,on)->yes.setEnabled(nearby.isChecked()&&access.isChecked());
        nearby.setOnCheckedChangeListener(toggle);access.setOnCheckedChangeListener(toggle);
        events.postDelayed(()->{if(dialog.isShowing())dialog.dismiss();},30000);
    }
    boolean current(int ticket,int focus,long agreed){
        return epoch==ticket&&focusEpoch==focus&&focused&&Trial.within(SystemClock.elapsedRealtime(),agreed);
    }
    void send(int ticket,int focus,long agreed,Profile selected,String token,Cloud.Control action,boolean supervised,String path,String title,boolean oneTap,java.time.Instant exceptionStamp){
        boolean posted=false;
        int[] http={0};
        try{
            if(!current(ticket,focus,agreed))throw new IllegalStateException();
            String base="/"+selected.id;
            Profile actual=new Profile(Cloud.get(token,base));
            if(!Trial.same(selected,actual))throw new IllegalStateException();
            Reading fresh=new Reading(Cloud.get(token,base+"/status"),java.time.Instant.now());
            org.json.JSONObject health=Cloud.get(token,base+"/health");
            Reachability.Sample probe=Reachability.Sample.parse(health,selected.id);
            ui(ticket,()->updateHealth(probe));
            if(!"ONLINE".equals(probe.raw)&&
                (oneTap||!supervised||!Reachability.repeated(probe,exceptionStamp,java.time.Instant.now())||
                 !Trial.cleanShortcut(actual,fresh,true,action,java.time.Instant.now())))throw new IllegalStateException();
            if(oneTap&&(!direct||!Trial.directClean(actual,fresh,true,action,java.time.Instant.now())))throw new IllegalStateException();
            String body;
            if(supervised){
                Trial.Route checked=Trial.route(actual,fresh,true,action,java.time.Instant.now());
                if(checked==null||!checked.label().equals(path))throw new IllegalStateException();
                body=checked.body();
            }else body=Actions.body(actual,fresh,true,action,java.time.Instant.now());
            synchronized(Trial.class){
                long now=System.currentTimeMillis(),delta=now-prefs.getLong("commandAt",0);
                if(oneTap&&"CLEAN".equals(prefs.getString("lastAction",""))&&delta>=0&&delta<60000){
                    ui(ticket,()->commandResult(ticket,t("Aguarde um minuto antes de repetir","Wait a minute before repeating","Espera un minuto antes de repetir")));return;
                }
                if(Trial.duplicate(action,prefs.getString("lastAction",""),delta)){
                    ui(ticket,()->commandResult(ticket,t("Aguarde 15 s antes de repetir","Wait 15 s before repeating","Espera 15 s antes de repetir")));return;
                }
                if(!current(ticket,focus,agreed)||!prefs.edit().putLong("commandAt",now).putString("lastAction",action.name()).commit())throw new IllegalStateException();
            }
            if((oneTap&&!direct)||!current(ticket,focus,agreed)||!Objects.equals(network,cm.getActiveNetwork()))throw new IllegalStateException();
            posted=true;final java.time.Instant submitted=java.time.Instant.now();
            ui(ticket,()->a.ui.result.setText(t("Envio em andamento","Sending","Enviando")));
            String status=Trial.status(Cloud.execute(token,actual,body,http));
            record(action,path,http[0],status);
            ui(ticket,()->{
                watchUntil=SystemClock.elapsedRealtime()+40000;
                beforeAction=fresh;watchingAction=action;followReads=0;
                lastEvidence=t("Aguardando movimento da nuvem","Waiting for motion data","Esperando movimiento");
                trace(submitted+" "+action+" HTTP="+http[0]+" "+status+" "+path+" before"+fresh.sample());
                submittedAt=submitted;beforeClean=action==Cloud.Control.CLEAN?fresh:null;
                cleanTelemetry=beforeClean==null?"NONE":"WAITING";
                afterCleanReads=0;
                commandResult(ticket,receipt());
                if(!oneTap&&focused&&!a.isFinishing()&&focusEpoch==focus)observe(title);
            });
        }catch(Exception e){
            int code=e instanceof Cloud.Failure?((Cloud.Failure)e).code:http[0];
            boolean sent=posted;
            if(sent)record(action,path,code,"UNKNOWN");
            if(code==403&&sent)prefs.edit().putBoolean("denied",true).apply();
            ui(ticket,()->{
                if(e instanceof Cloud.Failure&&((Cloud.Failure)e).renewed){
                    commandResult(ticket,t("Acesso renovado. Comando recusado e não repetido.","Access renewed. Command rejected and not repeated.","Acceso renovado. Comando rechazado sin repetir."));return;
                }
                if(code==401){expired();return;}
                String msg=code==403?t("Acesso negado. Confira as permissões.","Access denied. Check permissions.","Acceso denegado. Revisa los permisos."):
                    sent?t("Resposta incerta. Confira o robô.","Uncertain response. Check robot.","Respuesta incierta. Verifica el robot."):
                    t("Não enviado. Verifique dispositivo, conexão e estado.","Not sent. Check device, connection and state.","No enviado. Revisa el dispositivo, conexión y estado.");
                commandResult(ticket,(sent?receipt():code>0?"HTTP "+code:"")+" · "+msg);
                if(!oneTap&&sent&&code==0&&focused&&focusEpoch==focus)observe(title);
            });
        }
    }
    void record(Cloud.Control action,String path,int code,String status){
        prefs.edit().putString("route",path).putString("api",status).putInt("http",code).putString("attempt",action.name()+" · HTTP "+(code==0?"?":code)+" · "+status)
            .putLong("attemptAt",System.currentTimeMillis()).putInt("seen",0).apply();Journal.save(prefs);
    }
    String receipt(){
        if(!prefs.contains("attempt"))return "";
        int seen=prefs.getInt("seen",0);
        String path=prefs.getString("route","");
        int code=prefs.getInt("http",0);
        String api=prefs.getString("api","");
        boolean accepted="ACCEPTED".equals(api)||"COMPLETED".equals(api);
        String delivery=path.isEmpty()?"":path+"\n"+(code==0?t("Envio incerto","Delivery unknown","Envío incierto"):
            accepted?t("Enviado · aceito pelo servidor","Sent · accepted by server","Enviado · aceptado por servidor"):
            t("Enviado · sem aceite confirmado","Sent · acceptance unconfirmed","Enviado · sin aceptación confirmada"))+"\n";
        return Reading.date(java.time.Instant.ofEpochMilli(prefs.getLong("attemptAt",0)))+"\n"+prefs.getString("attempt","")+"\n"+delivery+t("Sem confirmação direta do dispositivo","No direct device confirmation","Sin confirmación directa del dispositivo")+"\n"+
            (seen==3?t("Não executado · robô não respondeu, segundo você","Not executed · you reported no response","No ejecutado · indicaste que no respondió"):seen==1?t("Executado · confirmado por você","Executed · confirmed by you","Ejecutado · confirmado por ti"):seen==2?t("Você não viu a ação","You did not see it","No observaste la acción"):t("Sem confirmação física","Not physically confirmed","Sin confirmación física"));
    }
    void observe(String title){
        if(!prefs.contains("attempt")){a.ui.result.setText(t("Nenhum envio registrado","No recorded attempt","Sin intentos registrados"));return;}
        long stamp=prefs.getLong("attemptAt",0);
        new AlertDialog.Builder(a).setTitle(title)
            .setMessage(receipt()+"\n"+t("Você viu o robô executar a ação?","Did you see the robot perform the action?","¿Viste al robot ejecutar la acción?"))
            .setPositiveButton(t("Sim","Yes","Sí"),(d,w)->observed(stamp,1))
            .setNegativeButton(t("Não respondeu","No response","No respondió"),(d,w)->observed(stamp,3))
            .setNeutralButton(t("Não sei","Unsure","No sé"),(d,w)->observed(stamp,0)).show();
    }
    void observed(long stamp,int seen){
        if(prefs.getLong("attemptAt",0)==stamp){prefs.edit().putInt("seen",seen).apply();Journal.save(prefs);a.ui.result.setText(receipt());}
    }
    void commandResult(int id,String result){
        polls=0;if(a.ui.active==2)Journal.render(a);a.ui.result.setText(result);message(result);android.widget.Toast.makeText(a,result,android.widget.Toast.LENGTH_LONG).show();
        timer.postDelayed(()->{if(id==epoch){pending=false;readOnly();}},4000);
    }

    Panel(Main a){
        this.a=a;
        prefs=Monitor.settings(a);Journal.save(prefs);cm=a.getSystemService(android.net.ConnectivityManager.class);
        LinearLayout card=a.box(a.root);
        a.line(card,"SmartThings   /   "+a.t("Nuvem","Cloud","Nube"),20,a.ink);
        output=a.line(card,a.t("Opcional · requer o robô já vinculado e um token de leitura Samsung.","Optional · requires a linked robot and Samsung read token.","Opcional · requiere el robot vinculado y un token de lectura Samsung."),15,a.muted);
        link=a.button(card,a.t("Consultar SmartThings","Read SmartThings","Consultar SmartThings"));
        link.setOnClickListener(v->prompt());
        a.line(card,t("Para controlar, autorize leitura e execução no site da Samsung. Se tiver apenas leitura, pare as consultas e conecte um novo token.","Grant read and execute in Samsung. Stop polling to replace a read-only token.","Autoriza lectura y ejecución en Samsung. Detén las consultas para cambiar el token.")+"  r:devices:*  +  x:devices:*",14,a.muted);
        quick=a.ui.secondary(card,"");quickLabel();quick.setOnClickListener(v->toggle());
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
        if(OAuth.configured())a.ui.secondary(card,t("Entrar com Samsung","Sign in with Samsung","Iniciar con Samsung")).setOnClickListener(v->{if(!pending){pause();OAuth.begin(this);}});
        a.ui.secondary(card,t("Desconectar SmartThings","Disconnect SmartThings","Desconectar SmartThings")).setOnClickListener(v->{
            new AlertDialog.Builder(a).setTitle("SmartThings").setMessage(t("Remover o acesso neste celular? O histórico e o Wi-Fi do robô serão preservados.","Remove access on this phone? History and robot Wi-Fi will remain.","¿Quitar acceso en este móvil? Se conservan historial y Wi-Fi."))
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton("OK",(d,i)->disconnect()).show();
        });
        Alerts.controls(a,card);
        Button erase=a.ui.secondary(card,"");erase.setText(a.t("Apagar credenciais salvas","Forget credentials","Borrar credenciales"));
        erase.setOnClickListener(v->{
            a.stopLocal();disconnect();a.state.setText(t("Sessão encerrada","Session closed","Sesión cerrada"));
            synchronized(Vault.class){prefs.edit().clear().apply();}
            output.setText(a.vault.clear()?a.t("Credenciais removidas","Credentials removed","Credenciales eliminadas"):a.t("Falha ao apagar","Removal failed","Error al borrar"));
        });
    }
    void disconnect(){
        String old=pat;
        if(a.vault.has("cloud"))try{old=new String(a.vault.load("cloud"),StandardCharsets.UTF_8);}catch(Exception ignored){}
        final String ref=old;
        pause();life.remembered=false;life.expired=false;OAuth.clear();
        synchronized(Vault.class){
            a.vault.remove("resume","cloud","last","selected","quick");
            prefs.edit().remove("expired").remove("denied").remove("trace").remove("attempt").remove("route").remove("seen").remove("attemptAt").apply();
        }
        message(t("SmartThings desconectado neste celular","SmartThings disconnected on this phone","SmartThings desconectado en este móvil"));
        if(OAuth.session(ref))executor.execute(()->{
            try{OAuth.disconnect(ref);}catch(Exception e){a.runOnUiThread(()->message(t("Sessão local removida. Verifique o acesso na Samsung.","Local session removed. Review access at Samsung.","Sesión local eliminada. Revisa Samsung.")));}
        });
    }
    void pause(){
        resetCloud();direct=false;quickLabel();life.detach();prefs.edit().putBoolean("paused",true).putBoolean("background",false).apply();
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
        remember.setChecked(a.vault.has("resume")||prefs.getBoolean("rememberChoice",false));
        remember.setText(a.t("Salvar no dispositivo","Save on device","Guardar en el dispositivo"));f.addView(remember);
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle("SmartThings")
          .setMessage(a.t("Use o token pessoal da Samsung com leitura de dispositivos. Para solicitar atualização, a Samsung pode exigir também execução. Não use senha ou Token V3.","Use a personal device-read token. Sent only to SmartThings. No passwords or V3 tokens.","Usa un token personal de lectura. Solo se envía a SmartThings. No uses contraseña ni token V3."))
          .setView(f).setNegativeButton(android.R.string.cancel,null)
          .setPositiveButton("OK",(d,i)->{String pat=input.getText().toString().trim();input.setText("");if(!pat.matches("[A-Za-z0-9._~-]{16,2048}")){message(t("Formato de token inválido","Invalid token format","Formato de token inválido"));return;}prefs.edit().putBoolean("rememberChoice",remember.isChecked()).apply();connect(pat,remember.isChecked());});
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
                    if(devices.size()==1&&position>=0&&profiles.get(previous)!=null&&profiles.get(previous).cleaner()){
                        choose(profiles.get(previous),token,save,id,true);return;
                    }
                    new AlertDialog.Builder(a).setTitle("SmartThings")
                    .setSingleChoiceItems(devices.values().toArray(new String[0]),position,(dialog,n)->{
                        dialog.dismiss();
                        if(id!=epoch)return;
                        choose(profiles.get(new ArrayList<>(devices.keySet()).get(n)),token,save,id,false);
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
    void choose(Profile chosen,String token,boolean save,int id,boolean same){
                        bind(chosen,token,save);
                        if(!same)prefs.edit().remove("route").remove("api").remove("http").remove("attempt").remove("attemptAt").remove("seen").remove("trace").apply();
                        prefs.edit().putBoolean("denied",false).putBoolean("paused",false).putBoolean("expired",false).apply();
                        synchronized(Vault.class){a.vault.remove("resume","last");if(!same)a.vault.remove("selected","quick");if(!save)a.vault.remove("cloud");for(int j=0;j<4;j++)prefs.edit().remove("shown"+j).apply();}
                        a.ui.select(0);
                        if(profile.capabilities.contains("robotCleanerWaterLevel"))a.ui.water.setText(t("Água · declarada, controle bloqueado","Water · reported, controls locked","Agua · declarada, control bloqueado"));
                        a.ui.capabilities.setText(t("Recursos declarados pelo SmartThings","Reported capabilities","Funciones declaradas")+"\n"+String.join(" · ",profile.capabilities));
                        poll(id,token,profile.id,save,0);
    }
    void manual(){
        if(pending||!life.visible)return;
        if(active()&&!life.online){message(t("Aguardando internet","Waiting for internet","Esperando internet"));return;}
        if(profile==null){a.ui.select(4);prompt();return;}
        polls=0;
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
                          refreshResult=ok?"ACCEPTED":"UNCONFIRMED";if(!ok)baseline=null;
                          message(ok?t("Pedido aceito · aguardando registros","Accepted · waiting for reports","Aceptado · esperando registros"):t("Pedido sem confirmação","Request unconfirmed","Solicitud sin confirmar"));
                          timer.postDelayed(()->poll(id,token,chosen.id,false,0),4000);
                      });
                  }catch(Exception e){
                      ui(id,()->{
                          pending=false;baseline=null;
                          int code=e instanceof Cloud.Failure?((Cloud.Failure)e).code:0;
                          if(e instanceof Cloud.Failure&&((Cloud.Failure)e).renewed){
                              message(t("Acesso renovado. Consultando sem reenviar.","Access renewed. Reading only.","Acceso renovado. Solo lectura."));
                              timer.postDelayed(()->poll(id,token,chosen.id,false,0),4000);return;
                          }
                          if(code==401){expired();return;}
                          refreshResult="HTTP_"+code;String reason=code==403?t("Sem permissão de execução. A leitura continua.","Execution denied. Reading continues.","Sin permiso de ejecución. Continúa la lectura."):t("Pedido falhou · ","Request failed · ","Error de solicitud · ")+error(e);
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
        boolean checkHealth=polls++==0||!"ONLINE".equals(healthCode)||SystemClock.elapsedRealtime()-lastHealth>=40000||SystemClock.elapsedRealtime()<watchUntil;
        executor.execute(()->{
            if(id!=epoch)return;
            try{
                Reachability.Sample connectivity=null;
                if(checkHealth){
                    try{connectivity=Reachability.Sample.parse(Cloud.get(token,"/"+device+"/health"),device);}
                    catch(Cloud.Failure ex){
                        if(ex.code==429||ex.code==401)throw ex;
                        connectivity=new Reachability.Sample("HTTP_"+ex.code,null);
                    }
                    catch(Exception ignored){connectivity=new Reachability.Sample("HEALTH_ERROR",null);}
                }
                Reachability.Sample healthResult=connectivity;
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
                    if(beforeAction!=null&&SystemClock.elapsedRealtime()>watchUntil+5000){
                        trace(data.fetched+" "+watchingAction+" WINDOW_ENDED");beforeAction=null;lastEvidence="";
                    }
                    if(beforeAction!=null){
                        followReads++;
                        String result=data.evidence(beforeAction,submittedAt,watchingAction);
                        trace(data.fetched+" "+watchingAction+" #"+followReads+" "+result+" health="+(healthResult==null?"-":healthResult.raw)+data.sample());
                        lastEvidence=watchingAction+" · "+("CONSISTENT_REPORT".equals(result)?
                            t("Movimento compatível na nuvem","Consistent motion report","Movimiento compatible"):
                            "OTHER_REPORT".equals(result)?t("Outro movimento informado","Different motion reported","Otro movimiento"):
                            t("Sem novo movimento na nuvem","No new motion report","Sin nuevo movimiento"));
                        if(followReads>=4||SystemClock.elapsedRealtime()>=watchUntil||"CONSISTENT_REPORT".equals(result)){
                            beforeAction=null;watchUntil=0;
                        }
                    }
                    if(beforeClean!=null){
                        afterCleanReads++;
                        cleanTelemetry=data.cleanEvidence(beforeClean,submittedAt);
                        if("NEW_CLEANING".equals(cleanTelemetry)||SystemClock.elapsedRealtime()>=watchUntil||afterCleanReads>=3)beforeClean=null;
                    }
                    reads++;pending=false;backoff=0;latest=data;wantSave=false;
                    life.last=SystemClock.elapsedRealtime();prefs.edit().putLong("checked",System.currentTimeMillis()).apply();
                    statusCode="OK";
                    if(healthResult!=null)updateHealth(healthResult);
                    Alerts.check(a,data,healthResult==null?null:healthCode);
                    if(data.items.isEmpty()){a.ui.clear(t("Sem dados reconhecidos","No supported data","Sin datos reconocidos"));a.ui.source.setText("SmartThings · "+healthText());}
                    else a.ui.render(data,healthText(),chosen.label);
                    busy(false);
                    a.ui.update.setText(chosen.refreshable()&&(requested==0||SystemClock.elapsedRealtime()-requested>=60000)?t("Atualizar agora","Refresh now","Actualizar ahora"):t("Consultar servidor","Read server","Consultar servidor"));
                    int interval=Session.nextSeconds("OFFLINE".equals(healthCode),data.movement(data.fetched)==null,baseline!=null);
                    if(cm.isActiveNetworkMetered()&&baseline==null)interval=Math.max(interval,90);
                    if(life.last<watchUntil&&"ONLINE".equals(healthCode)&&beforeAction!=null&&!cm.isActiveNetworkMetered())interval=followReads==1?6:12;
                    final int next=reach.interval(interval);retryIn=next;
                    if("CHECKING".equals(healthCode)&&a.current==null&&a.scan.isEnabled()&&a.ui.pref.getBoolean("localSearch",true)&&life.last-lastScan>60000&&"WIFI_INTERNET".equals(a.wifi.network())){
                        lastScan=life.last;a.start();
                    }
                    String msg=(chosen.refreshable()?t("Atualização disponível","Refresh available","Actualización disponible"):t("Somente consulta ao servidor","Server read only","Solo consulta al servidor"))+" · "+next+" s";
                    if(baseline!=null){
                        boolean newer=data.movementAdvanced(baseline);refreshResult=newer?"NEW_STATE":"NO_NEW_STATE";
                        msg=newer?t("Novo registro de movimento.","New motion report.","Nuevo registro de movimiento."):t("Pedido aceito, sem novo estado do robô.","Accepted, no new motion report.","Aceptado, sin nuevo movimiento.");
                        if(newer||SystemClock.elapsedRealtime()-requested>=60000)baseline=null;
                    }
                    if(!"ONLINE".equals(healthCode))msg=healthText()+" · "+t("nova consulta em ","retry in ","reintento en ")+next+" s";
                    if(!lastEvidence.isEmpty()&&prefs.contains("attempt"))a.ui.result.setText(receipt()+"\n"+lastEvidence);
                    if(!stored)msg=t("Token não salvo","Token not saved","Token no guardado");
                    if(data.items.isEmpty())msg=t("Sem atributos reconhecidos","No known attributes","Sin atributos reconocidos");
                    message(msg);
                    timer.postDelayed(()->poll(id,token,device,false,0),next*1000L);
                });
            }catch(Exception e){
                int code=e instanceof Cloud.Failure?((Cloud.Failure)e).code:0;
                ui(id,()->{
                    pending=false;busy(false);
                    if(code==401){expired();return;}
                    int wait=Cloud.retry(code,failures);
                    if(wait==0){pause();message(error(e));return;}
                    statusCode=code==0?"REQUEST_ERROR":"HTTP_"+code;
                    updateHealth(new Reachability.Sample("POLL_FAILED",null));
                    retryIn=wait;
                    String msg=error(e)+" · ↻ "+wait+" s";a.ui.suspend();a.ui.actions(profile,latest,false);a.ui.source.setText(t("Nuvem indisponível · cache","Cloud unavailable · cache","Nube no disponible · caché"));message(msg);
                    backoff=SystemClock.elapsedRealtime()+wait*1000L;
                    timer.postDelayed(()->poll(id,token,device,save,failures+1),wait*1000L);
                });
            }
        });
    }
}
