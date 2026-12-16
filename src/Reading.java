package dev.reviva.robot;
import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class Reading {
    enum Age { RECENT, OLD, UNKNOWN }
    static final class Item {
        final String key, raw;
        final Instant time;
        Item(String k,String v,String stamp){
            key=k;raw=v;
            Instant parsed=null;
            try{parsed=OffsetDateTime.parse(stamp).toInstant();}catch(Exception ignored){}
            time=parsed;
        }
        Age age(Instant now){
            if(time==null||time.isAfter(now))return Age.UNKNOWN;
            return time.isBefore(now.minusSeconds(300))?Age.OLD:Age.RECENT;
        }
    }
    final Map<String,Item> items=new LinkedHashMap<>();
    final Set<String> generic=new HashSet<>();
    final Set<String> current=new HashSet<>();
    Item recent(String key,Instant now){
        Item i=items.get(key);
        return i!=null&&i.age(now)==Age.RECENT&&i.time.compareTo(fetched)<=0&&!now.isBefore(fetched)?i:null;
    }
    Item movement(Instant now){
        Item best=null;
        for(String k:new String[]{Actions.MOV,Actions.CAP,Trial.GENERIC}){
            Item i=recent(k,now);
            if(i!=null&&(best==null||best.time.isBefore(i.time)))best=i;
        }
        return best;
    }
    long untilExpiry(Instant now){
        long delay=Long.MAX_VALUE;
        for(String key:items.keySet()){
            Item i=recent(key,now);
            if(i!=null)delay=Math.min(delay,Duration.between(now,i.time.plusSeconds(300)).toMillis()+1);
        }
        return delay;
    }
    boolean movementAdvanced(Reading before){
        Item m=movement(fetched);
        if(m==null||before==null)return false;
        Item prev=before.items.get(m.key);
        return prev==null||prev.time==null||m.time.isAfter(prev.time);
    }
    String cleanEvidence(Reading before){return cleanEvidence(before,before==null?null:before.fetched);}
    String cleanEvidence(Reading before,Instant sent){
        if(before==null)return "NONE";
        Item m=movement(fetched);
        if(m==null||!movementAdvanced(before)||sent==null||!m.time.isAfter(sent))return "NO_NEW_MOTION";
        return "cleaning".equals(m.raw)||"running".equals(m.raw)?"NEW_CLEANING":"NEW_OTHER";
    }
    Instant lastMotion(){
        Instant last=null;
        for(String key:new String[]{Actions.MOV,Actions.CAP,Trial.GENERIC}){
            Item i=items.get(key);
            if(i!=null&&i.time!=null&&!i.time.isAfter(fetched)&&(last==null||i.time.isAfter(last)))last=i.time;
        }
        return last;
    }
    String evidence(Reading before,Instant sent,Cloud.Control action){
        if(before==null||sent==null||action==null)return "NONE";
        Item m=movement(fetched);
        if(m==null||!movementAdvanced(before)||!m.time.isAfter(sent))return "NO_NEW_MOTION";
        boolean match=false;
        switch(action){
            case CLEAN:match=Arrays.asList("running","cleaning").contains(m.raw);break;
            case HOME:match=Arrays.asList("homing","seekingCharger","charging","docked").contains(m.raw);break;
            case STOP:match=Arrays.asList("stopped","idle").contains(m.raw);break;
            case PAUSE:match=Arrays.asList("paused","pause").contains(m.raw);break;
            default:return "UNSUPPORTED";
        }
        return match?"CONSISTENT_REPORT":"OTHER_REPORT";
    }
    String sample(){
        StringBuilder out=new StringBuilder();
        for(String key:new String[]{"battery",Actions.MOV,Actions.CAP,Trial.GENERIC,Actions.MODE}){
            Item i=items.get(key);
            if(i!=null){
                String value=i.raw;
                if(!"battery".equals(key)&&!Arrays.asList("auto","stop","cleaning","charging","idle","pause","homing","running","paused","docked","seekingCharger","stopped","manual","part","map","repeat","error","alarm","powerOff").contains(value))value="OTHER";
                out.append(" ").append(key).append("=").append(value).append("@").append(i.time);
            }
        }
        return out.toString();
    }
    String ages(Instant now){
        StringBuilder out=new StringBuilder();
        for(String k:new String[]{"battery",Actions.MOV,Actions.CAP,Trial.GENERIC}){
            Item i=items.get(k);
            if(i!=null)out.append("\n").append(k).append(" age_s=").append(i.age(now)==Age.UNKNOWN?"?":Duration.between(i.time,now).getSeconds());
        }
        return out.toString();
    }
    Instant newest(){
        Instant last=null;
        for(Item i:items.values())if(i.age(fetched)!=Age.UNKNOWN&&(last==null||i.time.isAfter(last)))last=i.time;
        return last;
    }
    final Instant fetched;
    Reading(JSONObject response,Instant now)throws Exception{
        fetched=now;
        JSONObject main=response.getJSONObject("components").getJSONObject("main");
        JSONObject g=main.optJSONObject(Trial.GENERIC);
        if(g!=null)for(String cmd:new String[]{"pause","stop"})if(Actions.contains(g,"supportedCommands",cmd))generic.add(cmd);
        JSONObject op=main.optJSONObject(Actions.CAP);
        if(op!=null)for(String cmd:new String[]{"start","pause","goHome"}){
            if(Actions.contains(op,"supportedOperatingStateCommands",cmd)&&(!op.has("supportedCommands")||Actions.contains(op,"supportedCommands",cmd)))current.add(cmd);
        }
        for(String k:new String[]{"battery","robotCleanerMovement","robotCleanerOperatingState","operationalState","robotCleanerCleaningMode","robotCleanerTurboMode","robotCleanerSuctionLevel","robotCleanerWaterLevel"}){
            JSONObject c=main.optJSONObject(k),a=c==null?null:c.optJSONObject(k.equals("robotCleanerOperatingState")?"operatingState":k);
            if(a==null||a.isNull("value"))continue;
            Object v=a.opt("value");String value=String.valueOf(v);
            if(k.equals("battery")){
                if(!(v instanceof Number)||!value.matches("[0-9]{1,3}")||Integer.parseInt(value)>100)continue;
            }else if(!(v instanceof String)||!value.matches("[a-zA-Z0-9_-]{1,48}"))continue;
            items.put(k,new Item(k,value,a.optString("timestamp","")));
        }
    }
    static String date(Instant time){
        return time==null?"—":DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm:ss",Locale.ROOT).withZone(ZoneId.systemDefault()).format(time);
    }
    boolean advanced(Reading other){
        if(other==null)return false;
        for(Item item:items.values()){
            Item old=other.items.get(item.key);
            if(old!=null&&old.time!=null&&item.time!=null&&item.time.isAfter(old.time)&&!item.time.isAfter(fetched))return true;
        }
        return false;
    }
    static String translate(String value,String lang){
        if(lang.equals("en"))return value;
        String[] entries={
            "auto|Automático|Automático","charging|Carregando|Cargando","charged|Carregada|Cargada",
            "full|Carga completa|Carga completa","homing|Voltando à base|Volviendo a la base",
            "idle|Em espera|En espera","cleaning|Em limpeza|Limpiando","running|Em operação|En funcionamiento",
            "paused|Em pausa|En pausa","pause|Em pausa|En pausa","alarm|Alerta|Alerta",
            "poweroff|Desligado|Apagado","manual|Manual|Manual","repeat|Repetir|Repetir",
            "reserve|Agendado|Programado","point|Pontual|Puntual","part|Por área|Por zona",
            "spot|Pontual|Puntual","stop|Parado|Detenido","stopped|Parado|Detenido",
            "map|Mapeamento|Mapeo","zigzag|Zigue-zague|Zigzag","edge|Limite|Bordes","boundary|Limite|Bordes",
            "on|Ligado|Activado","off|Desligado|Desactivado","silence|Silencioso|Silencioso",
            "extrasilence|Extrassilencioso|Extrasilencioso","low|Baixo|Bajo","high|Alto|Alto",
            "medium|Médio|Medio","normal|Padrão|Normal","completed|Concluída|Finalizada","error|Erro|Error","docked|Na base|En la base",
            "washingmop|Lavando o pano|Lavando la mopa","after|Pós-limpeza|Después de limpiar","seekingcharger|Voltando à base|Volviendo a la base","stuck|Preso|Atascado","dustbinfull|Coletor cheio|Depósito lleno","watertankempty|Reservatório vazio|Depósito vacío","offline|Desconectado|Sin conexión","online|Conectado|Conectado","ready|Pronto|Listo"
        };
        String code=value.toLowerCase(Locale.ROOT).replace("_","").replace("-","");
        for(String row:entries){
            String[] parts=row.split("[|]");
            if(parts[0].equals(code))return parts[lang.equals("es")?2:1];
        }
        return value;
    }
}
