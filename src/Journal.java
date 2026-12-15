package dev.reviva.robot;
import android.content.*;
import org.json.*;

/** Device-independent journal. No account identifiers, labels or JSON from the server. */
final class Journal {
    static JSONArray merge(JSONArray old,long time,String summary,String route,int seen)throws Exception{
        JSONArray result=new JSONArray();
        if(time>0&&!summary.isEmpty())result.put(new JSONObject().put("time",time).put("summary",summary).put("route",route).put("seen",seen));
        for(int i=0;i<old.length()&&result.length()<50;i++){
            JSONObject o=old.optJSONObject(i);
            if(o!=null&&o.optLong("time")!=time)result.put(o);
        }
        return result;
    }
    static synchronized void save(SharedPreferences prefs){
        try{
            JSONArray rows=merge(new JSONArray(prefs.getString("journal","[]")),prefs.getLong("attemptAt",0),
                prefs.getString("attempt",""),prefs.getString("route",""),prefs.getInt("seen",0));
            prefs.edit().putString("journal",rows.toString()).apply();
        }catch(Exception ignored){}
    }
    static void render(Main a){
        try{
            JSONArray rows=new JSONArray(Monitor.settings(a).getString("journal","[]"));
            StringBuilder text=new StringBuilder();
            for(int i=0;i<rows.length();i++){
                JSONObject row=rows.getJSONObject(i);
                int seen=row.optInt("seen");
                text.append(Reading.date(java.time.Instant.ofEpochMilli(row.getLong("time")))).append("\n")
                .append(row.getString("summary")).append("\n").append(row.optString("route")).append("\n")
                .append(seen==1?a.t("Execução confirmada por você","Confirmed by you","Confirmado por ti"):
                    seen==3?a.t("Não respondeu, segundo você","No response reported","Sin respuesta según tu informe"):
                    a.t("Sem confirmação física","No physical confirmation","Sin confirmación física")).append("\n\n");
            }
            a.ui.log.setText(text.length()==0?a.t("Nenhum comando registrado","No commands yet","Sin comandos"):text.toString().trim());
        }catch(Exception ignored){a.ui.log.setText("—");}
    }
}
