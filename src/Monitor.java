package dev.reviva.robot;

import android.app.job.*;
import android.content.*;
import android.os.*;
import java.time.*;
import org.json.*;

public final class Monitor extends JobService {
    static final int JOB=4404;
    static volatile boolean inApp;
    static SharedPreferences settings(Context c){return c.getSharedPreferences("session04",0);}
    static boolean configure(Context c,boolean enabled){
        JobScheduler scheduler=c.getSystemService(JobScheduler.class);
        if(!enabled){scheduler.cancel(JOB);return true;}
        if(scheduler.getPendingJob(JOB)!=null)return true;
        try{
            return scheduler.schedule(new JobInfo.Builder(JOB,new ComponentName(c,Monitor.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
                .setRequiresBatteryNotLow(true).setPeriodic(1800000L).build())==JobScheduler.RESULT_SUCCESS;
        }catch(RuntimeException e){return false;}
    }
    volatile int run;
    public boolean onStartJob(JobParameters job){
        SharedPreferences p=settings(this);
        Vault vault=new Vault(this);
        if(p.getBoolean("expired",false)||!Session.background(p.getBoolean("background",false),inApp,vault.has("resume")&&!p.getBoolean("paused",false),System.currentTimeMillis()-p.getLong("checked",0)))return false;
        final int ticket=++run;
        new Thread(()->{
            try{
                JSONObject saved=vault.readObject("resume");
                String id=saved.getString("device");
                if(!Cloud.validId(id)||inApp||run!=ticket)return;
                JSONObject status=Cloud.get(saved.getString("pat"),"/"+id+"/status");
                String health=null;
                if(p.getBoolean("alert1",false)&&!inApp&&ticket==run){
                    Reachability.Sample sample=Reachability.Sample.parse(Cloud.get(saved.getString("pat"),"/"+id+"/health"),id);
                    if("ONLINE".equals(sample.raw))health="ONLINE";
                    // Negative notifications require two checks in the foreground.
                }
                long now=System.currentTimeMillis();
                Reading reading=new Reading(status,Instant.ofEpochMilli(now));
                if(!reading.items.isEmpty()&&!inApp&&ticket==run){
                    synchronized(Vault.class){
                        if(!inApp&&ticket==run&&vault.has("resume")&&p.getBoolean("background",false)){
                            vault.writeObject("last",new JSONObject().put("device",id).put("time",now).put("data",status));
                            p.edit().putLong("checked",now).apply();
                            Alerts.check(this,reading,health);
                        }
                    }
                }
            }catch(Cloud.Failure e){
                if(e.code==401&&!inApp&&run==ticket)p.edit().putBoolean("expired",true).apply();
            }catch(Exception ignored){}finally{
                new Handler(Looper.getMainLooper()).post(()->{if(ticket==run)jobFinished(job,false);});
            }
        },"RobotMonitor").start();
        return true;
    }
    public boolean onStopJob(JobParameters job){run++;return false;}
}
