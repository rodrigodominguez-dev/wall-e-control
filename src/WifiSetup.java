package dev.reviva.robot;
import android.app.*;
import android.net.*;
import android.net.wifi.*;
import android.os.SystemClock;
import android.widget.*;
import java.net.*;
import java.util.*;

final class WifiSetup {
    final Main a;
    final TextView status,ap,offline;
    static final String FINE="android.permission.ACCESS_FINE_LOCATION";
    volatile String tcp="NOT_TESTED",environment="UNKNOWN";
    volatile long latency=-1;
    String t(String p,String e,String s){return a.t(p,e,s);}
    WifiSetup(Main a,LinearLayout parent){
        this.a=a;
        LinearLayout card=a.box(parent);
        a.line(card,t("Assistente Wi-Fi","Wi-Fi setup","Asistente Wi-Fi"),20,a.ink);
        a.line(card,t("Fique no Wi-Fi de casa. Não pressione botões no robô.","Stay on home Wi-Fi. Do not press robot buttons.","Usa el Wi-Fi de casa. No pulses botones del robot."),15,a.muted);
        a.button(card,t("Localizar e testar conexão","Find and test connection","Buscar y probar conexión")).setOnClickListener(v->{
            if(a.scan.isEnabled()){a.ui.pref.edit().putBoolean("localSearch",true).apply();a.start();}
        });
        status=a.line(card,t("Aguardando busca","Waiting for search","Esperando búsqueda"),15,a.ink);
        a.ui.secondary(card,t("Ver redes de configuração","Check setup networks","Ver redes de configuración")).setOnClickListener(v->nearby());
        ap=a.line(card,t("Opcional · a rede de configuração pode desaparecer após o pareamento.","Optional · setup Wi-Fi may disappear after pairing.","Opcional · la red puede desaparecer tras vincular."),14,a.muted);
        a.ui.secondary(card,t("Teste offline do POWERbot-E","POWERbot-E offline test","Prueba sin internet")).setOnClickListener(v->experiment());
        offline=a.line(card,"",14,a.muted);showObservation();
        a.ui.secondary(card,t("Encerrar sessão e busca local","End session and local search","Cerrar sesión y búsqueda local")).setOnClickListener(v->{
            a.ui.pref.edit().putBoolean("localSearch",false).apply();a.stopLocal();
            status.setText(t("Busca automática pausada","Auto search paused","Búsqueda automática pausada"));
        });
    }
    static String family(String ssid){
        if(ssid==null||ssid.length()>32)return "";
        String s=ssid.toLowerCase(Locale.ROOT);
        if(s.matches("robot_b8_[a-z0-9-]{1,23}"))return "robot_b8";
        if(s.matches("midea_b8_[a-z0-9-]{1,23}"))return "midea_b8";
        return "";
    }
    void nearby(){
        if(a.checkSelfPermission(FINE)==0){networks();return;}
        new AlertDialog.Builder(a).setTitle(t("Busca opcional","Optional search","Búsqueda opcional"))
        .setMessage(t("O Android exige localização precisa para listar redes. Os nomes não são salvos. A busca doméstica funciona sem essa permissão.","Android requires precise location to list Wi-Fi. Names are not saved. Home discovery works without permission.","Android requiere ubicación precisa para listar redes. No guardamos nombres. La búsqueda doméstica funciona sin permiso."))
        .setPositiveButton(android.R.string.ok,(d,i)->a.requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION",FINE},707))
        .setNegativeButton(android.R.string.cancel,null).show();
    }
    void networks(){
        try{
            if(a.checkSelfPermission(FINE)!=0)throw new SecurityException();
            WifiManager manager=a.getApplicationContext().getSystemService(WifiManager.class);
            Set<String> matches=new TreeSet<>();
            for(ScanResult result:manager.getScanResults()){
                long age=SystemClock.elapsedRealtime()-result.timestamp/1000;
                if(age<0||age>120000)continue;
                String f=family(result.SSID);if(!f.isEmpty())matches.add(f);
            }
            ap.setText(matches.isEmpty()?t("Nenhuma rede B8 recente. Mantenha o pareamento.","No recent B8 network. Keep pairing.","Sin redes B8 recientes. Conserva el vínculo."):t("Redes recentes · ","Recent networks · ","Redes recientes · ")+String.join(", ",matches));
        }catch(RuntimeException ex){ap.setText(t("Lista Wi-Fi indisponível. Use a busca doméstica.","Wi-Fi list unavailable. Use home search.","Lista Wi-Fi no disponible. Usa la búsqueda doméstica."));}
    }
    String network(){
        ConnectivityManager m=a.getSystemService(ConnectivityManager.class);
        Network net=m.getActiveNetwork();
        NetworkCapabilities c=net==null?null:m.getNetworkCapabilities(net);
        if(c==null||!c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)||!c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)||c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))return "NO_DIRECT_WIFI";
        return c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)?"WIFI_INTERNET":"WIFI_UNVERIFIED";
    }
    void reset(){
        latency=-1;tcp="NOT_TESTED";environment=network();
        status.setText(t("Rede alterada. Verifique o Wi-Fi.","Network changed. Check Wi-Fi.","La red cambió. Revisa el Wi-Fi."));
    }
    void begin(){
        latency=-1;tcp="NOT_TESTED";environment=network();
        status.setText(t("Procurando no Wi-Fi…","Searching Wi-Fi…","Buscando en Wi-Fi…"));
    }
    void probe(int ticket,Network net,InetAddress ip,int total){
        if(ticket!=a.generation)return;
        if(total!=1){
            tcp=total==0?"NOT_FOUND":"AMBIGUOUS";
            status.setText(total==0?t("Nenhum Samsung compatível. Confira o Wi-Fi de casa.","No matching Samsung. Check home Wi-Fi.","Sin Samsung compatible. Verifica el Wi-Fi."):t("Mais de um candidato. Confira os endereços abaixo.","Multiple candidates. Check addresses below.","Varios candidatos. Verifica las direcciones."));return;
        }
        String title=t("Perfil provável","Likely profile","Perfil probable")+" · Samsung VR05R5050WK/AZ\nUDP · robot_b8 · V3 · 2\n";
        tcp="CONNECTING";status.setText(title+"TCP 6444 …");
        a.worker.execute(()->{
            if(ticket!=a.generation||!net.equals(a.getSystemService(ConnectivityManager.class).getActiveNetwork()))return;
            long started=SystemClock.elapsedRealtime();
            boolean ok=false;
            try(Socket s=net.getSocketFactory().createSocket()){
                s.connect(new InetSocketAddress(ip,6444),2400);ok=true;
            }catch(Exception ignored){}
            final boolean success=ok;long elapsed=SystemClock.elapsedRealtime()-started;
            a.runOnUiThread(()->{
                if(ticket!=a.generation||!net.equals(a.getSystemService(ConnectivityManager.class).getActiveNetwork()))return;
                tcp=success?"OPEN":"FAILED";latency=elapsed;environment=network();
                a.ui.local.setVisibility(android.view.View.VISIBLE);
                a.ui.local.setText("Wi-Fi · TCP 6444 · "+(success?t("acessível","reachable","accesible"):t("sem resposta","no reply","sin respuesta"))+" · "+Reading.date(java.time.Instant.now()));
                status.setText(title+Reading.date(java.time.Instant.now())+"\n"+(success?t("TCP 6444 disponível","TCP 6444 reachable","TCP 6444 disponible")+" · "+elapsed+" ms\n"+t("Autenticação V3 pendente. Use somente credenciais locais próprias.","V3 authentication pending. Use your own local credentials.","Autenticación V3 pendiente. Usa credenciales locales propias."):t("TCP sem conexão. Confira a rede.","TCP unavailable. Check Wi-Fi.","No se pudo conectar por TCP.")));
                a.finishTest("UDP · robot_b8 · TCP 6444 "+tcp+" · "+elapsed+" ms");
                if(!a.panel.active())a.ui.feedback.setText(status.getText());
            });
        });
    }
    void experiment(){
        new AlertDialog.Builder(a).setTitle("POWERbot-E · "+network()).setMessage(t("Desative os dados móveis. Com o Wi-Fi da casa ativo e ambos sem internet, teste o app original ao lado do robô. Volte antes de restaurar a internet. Não redefina a rede. O Android só indica se conseguiu validar a internet.","Disable mobile data. Test the original app with home Wi-Fi active and both devices offline. Return before restoring internet. Do not reset Wi-Fi. Android only indicates internet validation.","Desactiva datos móviles. Prueba la app original con Wi-Fi activo y ambos sin internet. Vuelve antes de restaurar internet. No reinicies la red. Android solo indica validación."))
        .setNeutralButton(android.R.string.cancel,null).setPositiveButton(t("Funcionou","Worked","Funcionó"),(d,i)->save(1))
        .setNegativeButton(t("Não respondeu","No response","No respondió"),(d,i)->save(2)).show();
    }
    void save(int result){
        if(!network().equals("WIFI_UNVERIFIED")){
            offline.setText(t("Não registrado. Confira dados móveis e internet.","Not saved. Check mobile data and internet.","No registrado. Verifica datos e internet."));return;
        }
        a.ui.pref.edit().putInt("oemTest",result).putLong("oemTime",System.currentTimeMillis()).apply();showObservation();
    }
    void showObservation(){
        int result=a.ui.pref.getInt("oemTest",0);
        if(result!=0)offline.setText(t("Seu relato · ","Your report · ","Tu informe · ")+(result==1?t("Funcionou","Worked","Funcionó"):t("Não respondeu","No response","No respondió"))+" · "+Reading.date(java.time.Instant.ofEpochMilli(a.ui.pref.getLong("oemTime",0))));
    }
}
