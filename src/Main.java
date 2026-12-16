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
        wifi=new WifiSetup(this,root);
        panel=new Panel(this);
        ui.title(root,t("Diagnóstico avançado","Advanced diagnostics","Diagnóstico avanzado"),21);
        LinearLayout info=box(root);
        state=line(info,t("Pronto para buscar","Ready to search","Listo para buscar"),21,ink);
        line(info,t("Diagnóstico local · V3","Local diagnostics · V3","Diagnóstico local · V3"),15,muted);
        line(info,t("Use a rede doméstica do aspirador. Não é preciso refazer o pareamento.","Use your home network. Keep the current pairing.","Usa la misma red Wi-Fi del robot. Conserva la vinculación."),16,muted);
        scan=button(root,t("Buscar na rede local","Search local network","Buscar en la red local"));
        scan.setOnClickListener(v->{ui.pref.edit().putBoolean("localSearch",true).apply();start();});
        results=new LinearLayout(this);results.setOrientation(1);root.addView(results,-1,-2);
        line(root,t("Diagnóstico da sessão","Session diagnostics","Diagnóstico de sesión"),19,ink);
        history=line(root,t("Nenhum teste realizado","No tests yet","Sin pruebas"),15,muted);
        history.setTextIsSelectable(true);
        if(!ui.pref.getBoolean("guided",false))ui.guide();
        ui.title(root,t("Sobre","About","Información"),19);
        line(root,t("Atalhos exigem validação do estado pelo SmartThings.","Actions require SmartThings validation.","Acciones requieren validación de SmartThings."),14,muted);
        line(root,t("Versão experimental 0.10  ·  Confirmação antes de mover","Experimental 0.10  ·  Confirm before movement","Experimental 0.10  ·  Confirmar antes de mover"),13,accent);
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
        stopLocal();lanResponses=lanIgnored=lanCandidates=0;directed=false;wifi.begin();results.removeAllViews();scan.setEnabled(false);state.setText(t("Buscando…","Searching…","Buscando…"));
        final int scanTicket=generation;
        worker.execute(()->{
            String msg;
            try{msg=discover(scanTicket);}catch(Exception e){msg=t("Falha de rede","Network error","Error de red")+" · "+e.getClass().getSimpleName();}
            String result=msg;runOnUiThread(()->{if(scanTicket==generation){finishTest(result);if(wifi.tcp.equals("NOT_TESTED"))wifi.status.setText(result);}});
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
        int unknown=0;Set<InetAddress> candidates=new HashSet<>();
        try(DatagramSocket s=new DatagramSocket()){
            net.bindSocket(s);s.setBroadcast(true);s.setSoTimeout(350);
            InetAddress target=InetAddress.getByName("255.255.255.255");
            Set<InetAddress> targets=new LinkedHashSet<>();targets.add(target);
            for(LinkAddress addr:lp.getLinkAddresses()){
                int bits=addr.getPrefixLength();
                if(!(addr.getAddress() instanceof Inet4Address)||!addr.getAddress().isSiteLocalAddress()||bits<16||bits>30)continue;
                byte[] bytes=addr.getAddress().getAddress();
                for(int i=bits;i<32;i++)bytes[i/8]|=(byte)(128>>(i%8));
                targets.add(InetAddress.getByAddress(bytes));
            }
            // Only re-query a previously discovered compatible address on this Wi-Fi subnet.
            InetAddress previous=null;
            if(vault.has("discovery"))try{
                byte[] saved=vault.load("discovery");
                if(saved.length==4){
                    InetAddress ip=InetAddress.getByAddress(saved);
                    for(LinkAddress la:lp.getLinkAddresses()){
                        int bits=la.getPrefixLength();
                        if(ip.isSiteLocalAddress()&&!ip.equals(la.getAddress())&&bits>=16&&bits<=30&&
                            Protocol.sameNetwork(la.getAddress().getAddress(),saved,bits))previous=ip;
                    }
                }
            }catch(Exception ignored){}
            for(int round=0;round<2&&ticket==generation;round++){
                if(round==1&&candidates.isEmpty()&&previous!=null){
                    targets.add(previous);directed=true;
                }
                boolean sent=false;
                for(InetAddress dest:targets)for(int port:new int[]{6445,20086}){
                    try{s.send(new DatagramPacket(Protocol.QUERY,72,dest,port));sent=true;}
                    catch(IOException ignored){}
                }
                if(!sent)throw new IOException();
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
                        if(p.compatible())candidates.add(ip);found.add(ip);runOnUiThread(()->{if(ticket==generation)show(net,ip,p);});
                    }catch(Exception ignored){unknown++;}
                }
            }
        }
        InetAddress targetIp=candidates.size()==1?candidates.iterator().next():null;
        final int ignoredCount=unknown;
        runOnUiThread(()->{
            if(ticket!=generation)return;
            lanResponses=found.size();lanIgnored=ignoredCount;lanCandidates=candidates.size();
            if(targetIp!=null)try{vault.save("discovery",targetIp.getAddress());}catch(Exception ignored){}
            wifi.probe(ticket,net,targetIp,candidates.size());
        });
        return "B8 · "+found.size()+"   /   "+t("Outras respostas","Other replies","Otras respuestas")+" · "+unknown;
    }
    void show(Network net,InetAddress ip,Protocol p){
        if(isDestroyed())return;
        if(p.compatible())localPhase="DISCOVERED";
        if(!panel.active()&&!panel.pending&&p.compatible()){
            ui.source.setText(t("Wi-Fi local · detectado","Local Wi-Fi · discovered","Wi-Fi local · detectado"));
            ui.feedback.setText(t("Abra Ajustes para conferir o teste TCP e a autenticação.","See Settings for TCP and authentication.","Consulta Ajustes para TCP y autenticación."));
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
    WifiSetup wifi;
    public void onRequestPermissionsResult(int code,String[] names,int[] grants){
        super.onRequestPermissionsResult(code,names,grants);
        if(code==707)wifi.networks();
    }
    volatile int generation;
    volatile Socket current;
    volatile int lanResponses,lanIgnored,lanCandidates;
    volatile boolean directed;
    volatile long localLatency=-1,lastLocal;
    volatile int localReconnects;
    volatile String localPhase="IDLE",variant="UNVERIFIED";
    void stopLocal(){
        ui.local.setVisibility(View.GONE);localPhase="IDLE";
        generation++;
        Socket s=current;
        if(s!=null)try{s.close();}catch(Exception ignored){}
        scan.setEnabled(true);
    }
    void prompt(Network net,InetAddress ip,Button auth,Protocol p){
        LinearLayout f=new LinearLayout(this);f.setOrientation(1);f.setPadding(dp(18),0,dp(18),0);
        EditText token=secret(f,"Token · 128 hex"),key=secret(f,"Key · 64 hex");
        String id="v3:"+p.fingerprint+":"+ip.getHostAddress();
        CheckBox read=new CheckBox(this);
        read.setText(t("Consultar bateria e estado uma vez · B8 experimental","Read battery and status once · experimental B8","Leer batería y estado una vez · B8 experimental"));f.addView(read);
        CheckBox follow=new CheckBox(this);
        follow.setText(t("Monitorar leituras a cada 30 s por até 10 min com o app aberto","Check every 30 s for up to 10 min while open","Consultar cada 30 s hasta 10 min con la app abierta"));f.addView(follow);
        follow.setOnCheckedChangeListener((v,on)->{if(on)read.setChecked(true);});
        read.setOnCheckedChangeListener((v,on)->{if(!on)follow.setChecked(false);});
        CheckBox save=new CheckBox(this);
        save.setText(t("Salvar após validar","Save after validation","Guardar tras validar"));f.addView(save);
        ScrollView inputScroll=new ScrollView(this);inputScroll.addView(f);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(ip.getHostAddress())
          .setMessage(t("Confirme o IP no roteador. Use somente credenciais locais do seu robô. Nunca use a senha Wi-Fi.","Verify IP on your router. Only use your robot’s local credentials. Never use Wi-Fi passwords.","Verifica la IP en el router. Usa solo credenciales locales del robot. Nunca uses la contraseña Wi-Fi."))
          .setView(inputScroll).setNegativeButton(android.R.string.cancel,null).setPositiveButton("OK",(dialog,which)->{
              String a=token.getText().toString(),b=key.getText().toString();
              token.setText("");key.setText("");
              if(!a.matches("[a-fA-F0-9]{128}")||!b.matches("[a-fA-F0-9]{64}")){
                  finishTest(t("Formato inválido","Invalid format","Formato inválido"));return;
              }
              connect(net,ip,id,Protocol.hex(a+b),save.isChecked(),auth,p,read.isChecked(),follow.isChecked());
          });
        if(vault.has(id))builder.setNeutralButton(t("Usar salvo","Use saved","Usar guardado"),(d,i)->connect(net,ip,id,null,false,auth,p,read.isChecked(),follow.isChecked()));
        AlertDialog dlg=builder.create();
        dlg.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dlg.show();
    }
    void connect(Network net,InetAddress ip,String id,byte[] provided,boolean save,Button auth,Protocol device,boolean read,boolean follow){
        stopLocal();
        int ticket=generation;
        variant="UNVERIFIED";localLatency=-1;lastLocal=0;localReconnects=0;localPhase="CONNECTING";
        auth.setEnabled(false);state.setText("V3 …");
        worker.execute(()->{
            byte[] data=provided,tok=null,key=null;
            try{
                if(data==null)data=vault.load(id);
                if(data.length!=96)throw new IOException();
                tok=Arrays.copyOf(data,64);key=Arrays.copyOfRange(data,64,96);
                long until=SystemClock.elapsedRealtime()+600000;
                for(int attempt=0;attempt<=(follow?2:read?0:3)&&ticket==generation;attempt++){
                    if(attempt>0){
                        localReconnects=attempt;int seconds=1<<attempt;
                        report(ticket,"V3 · ↻ "+seconds+" s");
                        for(int i=0;i<seconds*5&&ticket==generation;i++)Thread.sleep(200);
                    }
                    if(ticket!=generation||!net.equals(getSystemService(ConnectivityManager.class).getActiveNetwork()))break;
                    try(Socket socket=net.getSocketFactory().createSocket()){
                        current=socket;
                        socket.connect(new InetSocketAddress(ip,6444),3000);socket.setSoTimeout(4000);
                        if(ticket!=generation||!net.equals(getSystemService(ConnectivityManager.class).getActiveNetwork()))return;
                        long opened=SystemClock.elapsedRealtime();
                        byte[] session=Protocol.handshake(socket.getInputStream(),socket.getOutputStream(),tok,key);
                        if(session==null){localPhase="AUTH_FAILED";
                            report(ticket,t("V3 não validado","V3 not verified","V3 sin verificar"));return;
                        }
                        if(ticket!=generation){Arrays.fill(session,(byte)0);return;}
                        localLatency=SystemClock.elapsedRealtime()-opened;lastLocal=System.currentTimeMillis();localPhase="AUTH_OK";
                        String msg=t("V3 autenticado","V3 authenticated","V3 autenticado")+" · "+localLatency+" ms";
                        if(save){
                            try{synchronized(vault){if(ticket==generation)vault.save(id,data);}}
                            catch(Exception ex){msg+=t(" · não salvo"," · not saved"," · sin guardar");}
                        }
                        try{
                            if(read&&ticket==generation&&device.compatible()&&net.equals(getSystemService(ConnectivityManager.class).getActiveNetwork())){
                                try{
                                    int sequence=0;
                                    do{
                                    if(ticket!=generation||!net.equals(getSystemService(ConnectivityManager.class).getActiveNetwork()))return;
                                    long started=SystemClock.elapsedRealtime();
                                    LocalStatus reading=LocalStatus.request(socket.getInputStream(),socket.getOutputStream(),session,device.device,sequence++);
                                    if(ticket!=generation)return;
                                    variant=reading.variant;localLatency=SystemClock.elapsedRealtime()-started;lastLocal=System.currentTimeMillis();localPhase=follow?"READ_OK":"READ_OK_CLOSED";
                                    report(ticket,msg+" · "+localLatency+" ms · "+variant+" · B8 "+t("experimental · última leitura","experimental · last report","experimental · última lectura")+" · "+Reading.date(java.time.Instant.now())+" · "+reading.battery+"% · "+Reading.translate(reading.movement(),language));
                                if(!follow)return;
                                    for(int wait=0;wait<150&&ticket==generation&&SystemClock.elapsedRealtime()<until;wait++)Thread.sleep(200);
                                    }while(ticket==generation&&SystemClock.elapsedRealtime()<until);
                                    if(ticket==generation)localPhase="READ_OK_CLOSED";
                                }catch(SocketTimeoutException|EOFException|SocketException lost){throw lost;}
                                catch(LocalStatus.VariantException other){
                                    if(ticket==generation){variant=other.variant;localPhase="UNSUPPORTED_FORMAT";report(ticket,msg+" · "+variant);}
                                }
                                catch(Exception invalid){localPhase="NO_VALID_REPLY";report(ticket,msg+t(" · Sem resposta B8 validada"," · No verified B8 response"," · Sin respuesta B8 verificada"));}
                                return;
                            }
                        }finally{Arrays.fill(session,(byte)0);}
                        if(read)return;
                        report(ticket,msg);
                        socket.setKeepAlive(true);socket.setSoTimeout(1000);
                        byte[] buffer=new byte[256];
                        while(ticket==generation&&net.equals(getSystemService(ConnectivityManager.class).getActiveNetwork())){
                            try{if(socket.getInputStream().read(buffer)<0)break;}catch(SocketTimeoutException idle){}
                        }
                    }catch(IOException lost){if(follow?attempt==2||SystemClock.elapsedRealtime()>=until:read||attempt==3)throw lost;}
                    finally{current=null;}
                }
                if(ticket==generation)localPhase="DISCONNECTED";report(ticket,t("V3 desconectado","V3 disconnected","V3 desconectado"));
            }catch(Exception e){if(ticket==generation)localPhase="FAILED";report(ticket,t("V3 indisponível","V3 unavailable","V3 no disponible"));}
            finally{
                for(byte[] bytes:new byte[][]{tok,key,data})if(bytes!=null)Arrays.fill(bytes,(byte)0);
                runOnUiThread(()->auth.setEnabled(true));
            }
        });
    }
    void report(int ticket,String msg){
        runOnUiThread(()->{if(ticket==generation){
            finishTest(msg);wifi.status.setText(msg);
            ui.local.setVisibility(View.VISIBLE);ui.local.setText("Wi-Fi · "+msg);
        }});
    }
    protected void onResume(){super.onResume();panel.foreground(true);}
    protected void onPause(){panel.foreground(false);super.onPause();}
    protected void onStart(){super.onStart();panel.enter();}
    protected void onStop(){
        if(current!=null){state.setText(t("Sessão pausada","Session paused","Sesión pausada"));wifi.status.setText(state.getText());}
        stopLocal();panel.leave();super.onStop();
    }
    protected void onDestroy(){stopLocal();worker.shutdown();panel.executor.shutdownNow();super.onDestroy();}
}
