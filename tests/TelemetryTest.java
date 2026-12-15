package dev.reviva.robot;
import java.time.*;
import org.json.*;

public class TelemetryTest {
    static int total;
    static void check(boolean value){if(!value)throw new AssertionError(++total);total++;}
    static Instant now=Instant.parse("2026-12-15T22:58:12Z");
    static Instant old=Instant.parse("2026-12-15T22:29:53Z");
    static Reading read(Instant charge,Instant move,Instant op)throws Exception{
        JSONObject main=new JSONObject();
        main.put("battery",new JSONObject().put("battery",new JSONObject().put("value",99).put("timestamp",charge.toString())));
        main.put(Actions.MOV,new JSONObject().put(Actions.MOV,new JSONObject().put("value","charging").put("timestamp",move.toString())));
        if(op!=null)main.put(Actions.CAP,new JSONObject().put("operatingState",new JSONObject().put("value","running").put("timestamp",op.toString())));
        return new Reading(new JSONObject().put("components",new JSONObject().put("main",main)),now);
    }
    public static void main(String[] args)throws Exception{
        Reading r=read(old,old,null);
        check(r.movement(now)==null);check(r.recent("battery",now)==null);
        check(r.items.get("battery").raw.equals("99"));check(r.items.get(Actions.MOV).raw.equals("charging"));
        check(r.ages(now).contains("age_s=1699"));check(r.untilExpiry(now)==Long.MAX_VALUE);
        Reading batteryOnly=read(now,old,null);
        check(batteryOnly.movement(now)==null);check(!batteryOnly.movementAdvanced(r));
        check(batteryOnly.recent("battery",now)!=null);
        Reading current=read(old,old,now);
        check(current.movement(now).raw.equals("running"));check(current.movementAdvanced(r));
        check(current.recent("battery",now)==null);
        check(current.untilExpiry(now)==300001);
        check(current.movement(now.plusSeconds(300))!=null);
        check(current.movement(now.plusMillis(300001))==null);
        check(!current.movementAdvanced(current));
        check(read(old,now.plusSeconds(4),null).movement(now.plusSeconds(6))==null);
        check(read(now,now.minusSeconds(3),now).movement(now).raw.equals("running"));
        check(read(now,now,now.minusSeconds(3)).movement(now).raw.equals("charging"));
        System.out.println(total+" telemetry checks OK");
    }
}
