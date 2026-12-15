package dev.reviva.robot;

import android.app.*;
import android.os.*;
import android.net.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.net.*;
import java.util.*;
import java.io.*;
import java.util.concurrent.*;

public class Main extends Activity {
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    LinearLayout root,results;
    TextView state,history;
    Button scan;
    int ink,muted,colorPanel,accent;
    String language=Locale.getDefault().getLanguage();
    String t(String pt,String en,String es){return language.equals("pt")?pt:language.equals("es")?es:en;}
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));return d;
    }
    TextView line(LinearLayout parent,String s,int size,int color){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);
        v.setPadding(0,dp(6),0,dp(6)); parent.addView(v);return v;
    }
    Button button(LinearLayout parent,String s){
        Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(0xff052625);
        b.setBackground(shape(0xff62e4ca));b.setMinHeight(dp(54));b.setPadding(dp(12),dp(8),dp(12),dp(8));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(5),0,dp(5));parent.addView(b,lp);return b;
    }
    LinearLayout box(LinearLayout parent){
        LinearLayout v=new LinearLayout(this);v.setOrientation(1);v.setBackground(shape(colorPanel));
        v.setPadding(dp(18),dp(14),dp(18),dp(16));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(10),0,dp(14));
        parent.addView(v,lp);return v;
    }
    Dashboard ui;
    public void onCreate(Bundle b){
        super.onCreate(b);
        vault=new Vault(this);
        ui=new Dashboard(this);
        panel=new Panel(this);
        ui.title(root,t("Diagnóstico avançado","Advanced diagnostics","Diagnóstico avanzado"),21);
        LinearLayout info=box(root);
        state=line(info,t("Pronto para buscar","Ready to search","Listo para buscar"),21,ink);
        line(info,t("Diagnóstico local · V3","Local diagnostics · V3","Diagnóstico local · V3"),15,muted);
        line(info,t("Use o Wi-Fi do robô. Sem Token e Key locais, use o SmartThings.","Use the robot’s Wi-Fi network. Keep the current pairing.","Usa la misma red Wi-Fi del robot. Conserva la vinculación."),16,muted);
        scan=button(root,t("Buscar na rede local","Search local network","Buscar en la red local"));
        scan.setOnClickListener(v->{ui.pref.edit().putBoolean("localSearch",true).apply();start();});
        results=new LinearLayout(this);results.setOrientation(1);root.addView(results,-1,-2);
        line(root,t("Diagnóstico da sessão","Session diagnostics","Diagnóstico de sesión"),19,ink);
        history=line(root,t("Nenhum teste realizado","No tests yet","Sin pruebas"),15,muted);
        history.setTextIsSelectable(true);
        if(!ui.pref.getBoolean("guided",false))ui.guide();
        ui.title(root,t("Sobre","About","Información"),19);
        line(root,t("Atalhos exigem validação do estado pelo SmartThings.","Actions require SmartThings validation.","Acciones requieren validación de SmartThings."),14,muted);
        line(root,t("Versão experimental 0.5  ·  Confirmação antes de mover","Experimental 0.5  ·  Confirm before movement","Experimental 0.5  ·  Confirmar antes de mover"),13,accent);
    }
    void finishTest(String s){
        if(isDestroyed())return;
        state.setText(s);scan.setEnabled(true);
        if(!panel.active()&&!panel.pending&&results.getChildCount()==0)ui.feedback.setText(s);
        String prev=history.getText().toString();
        history.setText(java.text.DateFormat.getTimeInstance().format(new Date())+"   "+s+"\n"+(prev.contains("\n")?prev.substring(0,Math.min(600,prev.length())):""));
    }
    void start(){
        if(!panel.active()&&!panel.pending)ui.clear(t("Buscando…","Searching…","Buscando…"));
        stopLocal();results.removeAllViews();scan.setEnabled(false);state.setText(t("Buscando…","Searching…","Buscando…"));
        final int scanTicket=generation;
        worker.execute(()->{
            String msg;
            try{msg=discover(scanTicket);}catch(Exception e){msg=t("Falha de rede","Network error","Error de red")+" · "+e.getClass().getSimpleName();}
            String result=msg;runOnUiThread(()->{if(scanTicket==generation)finishTest(result);});
        });
    }
    String discover(int ticket) throws Exception {
        ConnectivityManager cm=getSystemService(ConnectivityManager.class);
        Network net=cm.getActiveNetwork();
        NetworkCapabilities cap=net==null?null:cm.getNetworkCapabilities(net);
        if(cap==null||!cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)||!cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN))
            return t("Use Wi-Fi direto, sem VPN","Use Wi-Fi without VPN","Usa Wi-Fi sin VPN");
        LinkProperties lp=cm.getLinkProperties(net);
        if(lp==null)throw new IOException();
        Set<InetAddress> found=new HashSet<>();
        int unknown=0;
        try(DatagramSocket s=new DatagramSocket()){
            net.bindSocket(s);s.setBroadcast(true);s.setSoTimeout(350);
            InetAddress target=InetAddress.getByName("255.255.255.255");
            for(int round=0;round<2&&ticket==generation;round++){
                for(int port:new int[]{6445,20086})s.send(new DatagramPacket(Protocol.QUERY,72,target,port));
                long until=SystemClock.elapsedRealtime()+2300;
                while(ticket==generation&&SystemClock.elapsedRealtime()<until && found.size()<12){
                    DatagramPacket d=new DatagramPacket(new byte[2049],2049);
                    try{s.receive(d);}catch(SocketTimeoutException e){continue;}
                    InetAddress ip=d.getAddress();
                    if(found.contains(ip)||!(ip instanceof Inet4Address)||!ip.isSiteLocalAddress())continue;
                    boolean local=false;
                    for(LinkAddress la:lp.getLinkAddresses()){
                        if(la.getAddress() instanceof Inet4Address && Protocol.sameNetwork(la.getAddress().getAddress(),ip.getAddress(),la.getPrefixLength()))local=true;
                    }
                    if(!local)continue;
                    try{
                        Protocol p=new Protocol(Arrays.copyOf(d.getData(),d.getLength()));
                        found.add(ip);runOnUiThread(()->{if(ticket==generation)show(net,ip,p);});
                    }catch(Exception ignored){unknown++;}
                }
            }
        }
        return "B8 · "+found.size()+"   /   "+t("Outras respostas","Other replies","Otras respuestas")+" · "+unknown;
    }
    void show(Network net,InetAddress ip,Protocol p){
        if(isDestroyed())return;
        if(!panel.active()&&!panel.pending&&p.compatible()){
            ui.source.setText(t("Wi-Fi local · detectado","Local Wi-Fi · discovered","Wi-Fi local · detectado"));
            ui.feedback.setText(t("Descoberta sem leitura de estado. Use o SmartThings para consultar.","Discovery only. Use SmartThings for readings.","Solo detección. Consulta SmartThings."));
        }
        LinearLayout card=box(results);
        line(card,p.family+"   /   "+(p.v3?"V3":"V2")+"   ·   "+(p.subtype<0?"—":p.subtype),19,accent);
        line(card,ip.getHostAddress()+"  ·  TCP "+p.port,16,ink);
        line(card,t("Candidato sem identidade verificada","Unverified candidate","Candidato sin verificar"),14,muted);
        if(p.compatible()){
            Button auth=button(card,t("V3 · tenho Token e Key","Test authentication","Probar autenticación"));
            auth.setOnClickListener(v->prompt(net,ip,auth,p));
        }
    }
    EditText secret(LinearLayout form,String hint){
        EditText e=new EditText(this);e.setHint(hint);e.setInputType(129);e.setSaveEnabled(false);
        e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);form.addView(e,-1,-2);return e;
    }
    Vault vault;
    Panel panel;
    volatile int generation;
    volatile Socket current;
    void stopLocal(){
        ui.local.setVisibility(View.GONE);
        generation++;
        Socket s=current;
        if(s!=null)try{s.close();}catch(Exception ignored){}
        scan.setEnabled(true);
    }
    void prompt(Network net,InetAddress ip,Button auth,Protocol p){
        LinearLayout f=new LinearLayout(this);f.setOrientation(1);f.setPadding(dp(18),0,dp(18),0);
        EditText token=secret(f,"Token · 128 hex"),key=secret(f,"Key · 64 hex");
        String id="v3:"+p.fingerprint+":"+ip.getHostAddress();
        CheckBox save=new CheckBox(this);
        save.setText(t("Salvar após validar","Save after validation","Guardar tras validar"));f.addView(save);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(ip.getHostAddress())
          .setMessage(t("Confirme o IP no roteador. Use somente credenciais locais do seu robô. Nunca use a senha Wi-Fi.","Verify IP on your router. Only use your robot’s local credentials. Never use Wi-Fi passwords.","Verifica la IP en el router. Usa solo credenciales locales del robot. Nunca uses la contraseña Wi-Fi."))
          .setView(f).setNegativeButton(android.R.string.cancel,null).setPositiveButton("OK",(dialog,which)->{
              String a=token.getText().toString(),b=key.getText().toString();
              token.setText("");key.setText("");
              if(!a.matches("[a-fA-F0-9]{128}")||!b.matches("[a-fA-F0-9]{64}")){
                  finishTest(t("Formato inválido","Invalid format","Formato inválido"));return;
              }
              connect(net,ip,id,Protocol.hex(a+b),save.isChecked(),auth);
          });
        if(vault.has(id))builder.setNeutralButton(t("Usar salvo","Use saved","Usar guardado"),(d,i)->connect(net,ip,id,null,false,auth));
        AlertDialog dlg=builder.create();
        dlg.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dlg.show();
    }
    void connect(Network net,InetAddress ip,String id,byte[] provided,boolean save,Button auth){
        stopLocal();
        int ticket=generation;
        auth.setEnabled(false);state.setText("V3 …");
        worker.execute(()->{
            byte[] data=provided,tok=null,key=null;
            try{
                if(data==null)data=vault.load(id);
                if(data.length!=96)throw new IOException();
                tok=Arrays.copyOf(data,64);key=Arrays.copyOfRange(data,64,96);
                for(int attempt=0;attempt<=3&&ticket==generation;attempt++){
                    if(attempt>0){
                        int seconds=1<<attempt;
                        report(ticket,"V3 · ↻ "+seconds+" s");
                        for(int i=0;i<seconds*5&&ticket==generation;i++)Thread.sleep(200);
                    }
                    if(ticket!=generation||!net.equals(getSystemService(ConnectivityManager.class).getActiveNetwork()))break;
                    try(Socket socket=net.getSocketFactory().createSocket()){
                        current=socket;
                        socket.connect(new InetSocketAddress(ip,6444),3000);socket.setSoTimeout(4000);
                        if(ticket!=generation)return;
                        if(!Protocol.authenticate(socket.getInputStream(),socket.getOutputStream(),tok,key)){
                            report(ticket,t("V3 não validado","V3 not verified","V3 sin verificar"));return;
                        }
                        String msg=t("V3 autenticado","V3 authenticated","V3 autenticado");
                        if(save){
                            try{synchronized(vault){if(ticket==generation)vault.save(id,data);}}
                            catch(Exception ex){msg+=t(" · não salvo"," · not saved"," · sin guardar");}
                        }
                        report(ticket,msg);
                        socket.setKeepAlive(true);socket.setSoTimeout(1000);
                        byte[] buffer=new byte[256];
                        while(ticket==generation&&net.equals(getSystemService(ConnectivityManager.class).getActiveNetwork())){
                            try{if(socket.getInputStream().read(buffer)<0)break;}catch(SocketTimeoutException idle){}
                        }
                    }catch(IOException lost){if(attempt==3)throw lost;}
                    finally{current=null;}
                }
                report(ticket,t("V3 desconectado","V3 disconnected","V3 desconectado"));
            }catch(Exception e){report(ticket,t("V3 indisponível","V3 unavailable","V3 no disponible"));}
            finally{
                for(byte[] bytes:new byte[][]{tok,key,data})if(bytes!=null)Arrays.fill(bytes,(byte)0);
                runOnUiThread(()->auth.setEnabled(true));
            }
        });
    }
    void report(int ticket,String msg){
        runOnUiThread(()->{if(ticket==generation){
            finishTest(msg);
            ui.local.setVisibility(View.VISIBLE);ui.local.setText("Wi-Fi · "+msg);
        }});
    }
    protected void onResume(){super.onResume();panel.foreground(true);}
    protected void onPause(){panel.foreground(false);super.onPause();}
    protected void onStart(){super.onStart();panel.enter();}
    protected void onStop(){
        if(current!=null)state.setText(t("Sessão pausada","Session paused","Sesión pausada"));
        stopLocal();panel.leave();super.onStop();
    }
    protected void onDestroy(){stopLocal();worker.shutdown();panel.executor.shutdownNow();super.onDestroy();}
}
