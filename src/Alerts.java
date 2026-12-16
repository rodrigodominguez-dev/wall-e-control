package dev.reviva.robot;
import android.app.*;
import android.content.*;
import android.os.Build;
import android.widget.*;
import java.util.Locale;
import java.time.Instant;

final class Alerts {
    static final String PERMISSION="android.permission.POST_NOTIFICATIONS";
    static final String[][] names={
        {"Bateria até 20%","Battery at or below 20%","Batería hasta 20%"},
        {"SmartThings indica indisponibilidade","SmartThings reports unavailable","SmartThings indica indisponibilidad"},
        {"Erro de operação","Operating error","Error de funcionamiento"},
        {"Limpeza concluída","Cleaning completed","Limpieza finalizada"}};
    static void controls(Main a,LinearLayout parent){
        SharedPreferences p=Monitor.settings(a);
        a.ui.secondary(parent,a.t("Notificações","Notifications","Notificaciones")).setOnClickListener(v->{
            String[] labels=new String[names.length];boolean[] flags=new boolean[labels.length];
            for(int i=0;i<labels.length;i++){
                String[] n=names[i];labels[i]=a.t(n[0],n[1],n[2]);flags[i]=p.getBoolean("alert"+i,false);
            }
            new AlertDialog.Builder(a).setTitle(a.t("Alertas nas consultas","Polling alerts","Avisos en consultas"))
            .setMultiChoiceItems(labels,flags,(d,i,on)->flags[i]=on)
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->{
                boolean any=false;SharedPreferences.Editor edit=p.edit();
                for(int i=0;i<flags.length;i++){edit.putBoolean("alert"+i,flags[i]);any|=flags[i];}
                edit.apply();
                if(any&&Build.VERSION.SDK_INT>=33&&a.checkSelfPermission(PERMISSION)!=0)a.requestPermissions(new String[]{PERMISSION},402);
            }).show();
        });
        a.ui.secondary(parent,a.t("Compartilhar diagnóstico","Share diagnostics","Compartir diagnóstico")).setOnClickListener(v->{
            String report="Wall-E 0.10 / API "+Build.VERSION.SDK_INT+"\nbackground="+p.getBoolean("background",false)
                +"\nexpired="+p.getBoolean("expired",false)+"\nconnected="+a.panel.active()
                +"\nnetwork="+a.panel.life.online+"\nattributes="+(a.panel.latest==null?0:a.panel.latest.items.size());
            report+="\n"+a.panel.reach.diagnostic()+"\nstatus="+a.panel.statusCode+" / next_s="+a.panel.retryIn;
            report+="\nsource=SmartThings / auth="+(OAuth.session(a.panel.pat)?"OAuth":a.panel.active()?"PAT":"none")+"\n"+p.getString("trace","");
            report+="\ncleanTelemetry="+a.panel.cleanTelemetry+" / subsequentReads="+a.panel.afterCleanReads;
            report+="\nWiFi="+a.wifi.environment+" / TCP6444="+a.wifi.tcp+" / ms="+a.wifi.latency+" / OEM="+a.ui.pref.getInt("oemTest",0);
            report+="\nUDP parsed="+a.lanResponses+" ignored="+a.lanIgnored+" candidates="+a.lanCandidates+" directed="+a.directed;
            report+="\nB8="+a.variant+"\nlocal="+a.localPhase+"\nlatencyMs="+a.localLatency+"\nreconnects="+a.localReconnects+"\nlastLocal="+(a.lastLocal==0?"-":Reading.date(Instant.ofEpochMilli(a.lastLocal)));
            if(p.contains("attempt"))report+="\n"+p.getString("attempt","")+" / "+p.getString("route","")+" / observation="+p.getInt("seen",0);
            if(a.panel.profile!=null){
                for(String cap:new String[]{Trial.GENERIC,Actions.CAP,Actions.MOV,Actions.MODE,"refresh","robotCleanerWaterLevel","robotCleanerTurboMode","robotCleanerSuctionLevel"})report+="\n"+cap+"="+a.panel.profile.capabilities.contains(cap);
                if(a.panel.latest!=null)report+="\ncommands="+a.panel.latest.current+a.panel.latest.ages(Instant.now())+"\nstatusReads="+a.panel.reads+"\nrefresh="+a.panel.refreshResult;
            }
            a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,report),"Wall-E Control"));
        });
    }
    static boolean[] flags(Reading data,String health,Instant now){
        Reading.Item b=data.items.get("battery"),op=data.items.get(Actions.CAP);
        String value=op!=null&&op.age(now)==Reading.Age.RECENT?op.raw:"";
        return new boolean[]{b!=null&&b.age(now)==Reading.Age.RECENT&&Integer.parseInt(b.raw)<=20,
            "OFFLINE".equals(health),"error".equals(value),"completed".equals(value)};
    }
    static synchronized void check(Context c,Reading r,String health){
        try{
            SharedPreferences p=Monitor.settings(c);
            String lang=c.getSharedPreferences("appearance",0).getString("lang",Locale.getDefault().getLanguage());
            NotificationManager m=c.getSystemService(NotificationManager.class);
            if(!m.areNotificationsEnabled())return;
            boolean[] values=flags(r,health,Instant.now());
            for(int i=0;i<values.length;i++){
                if(!p.getBoolean("alert"+i,false))continue;
                Reading.Item item=r.items.get(i==0?"battery":Actions.CAP);
                if(i==1?(!"OFFLINE".equals(health)&&!"ONLINE".equals(health)):(item==null||item.age(Instant.now())!=Reading.Age.RECENT))continue;
                String key="shown"+i;
                if(values[i]==p.getBoolean(key,false))continue;
                if(values[i]){
                    String text=names[i][lang.equals("pt")?0:lang.equals("es")?2:1];
                    m.createNotificationChannel(new NotificationChannel("robot04","Wall-E Control",NotificationManager.IMPORTANCE_DEFAULT));
                    PendingIntent tap=PendingIntent.getActivity(c,1,new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
                    m.notify(440+i,new Notification.Builder(c,"robot04").setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("Wall-E Control · SmartThings").setContentText(text).setContentIntent(tap).setAutoCancel(true).build());
                }else m.cancel(440+i);
                p.edit().putBoolean(key,values[i]).apply();
            }
        }catch(RuntimeException ignored){}
    }
}
