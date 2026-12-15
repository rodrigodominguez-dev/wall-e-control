package dev.reviva.robot;
import java.time.*;
import org.json.*;
public class ReadingTest {
    static int count;
    static void expect(boolean value){if(!value)throw new AssertionError(count);count++;}
    static Instant now=Instant.parse("2026-12-15T22:29:00Z");
    static Reading.Item sample(String ts){return new Reading.Item("battery","57",ts);}
    public static void main(String[] args)throws Exception{
        expect(sample("2026-12-14T19:29:00-03:00").age(now)==Reading.Age.OLD);
        expect(sample("2026-12-15T19:24:00-03:00").age(now)==Reading.Age.RECENT);
        expect(sample("2026-12-15T22:23:59Z").age(now)==Reading.Age.OLD);
        expect(sample("2026-12-15T22:28:59.123Z").age(now)==Reading.Age.RECENT);
        expect(sample("2026-12-15T22:29:01Z").age(now)==Reading.Age.UNKNOWN);
        expect(sample("").age(now)==Reading.Age.UNKNOWN);
        expect(sample("invalid").age(now)==Reading.Age.UNKNOWN);
        expect(sample("2026-12-15T22:29:00").age(now)==Reading.Age.UNKNOWN);
        JSONObject fixture=new JSONObject("{components:{main:{battery:{battery:{value:57,timestamp:'2026-12-14T19:29:00-03:00'}},robotCleanerOperatingState:{operatingState:{value:'running',timestamp:'2026-12-15T22:28:55Z'}}}}}");
        Reading r=new Reading(fixture,now);
        expect(r.items.size()==2);
        expect(r.items.get("battery").age(now)==Reading.Age.OLD);
        expect(r.items.get("robotCleanerOperatingState").age(now)==Reading.Age.RECENT);
        expect(!new Reading(fixture,now.plusSeconds(15)).advanced(r));
        fixture.getJSONObject("components").getJSONObject("main").getJSONObject("battery").getJSONObject("battery").put("timestamp","2026-12-15T22:28:00Z");
        expect(new Reading(fixture,now).advanced(r));
        expect(Reading.translate("auto","pt").equals("Automático"));
        expect(Reading.translate("charging","pt").equals("Carregando"));
        expect(Reading.translate("zig_zag","pt").equals("Zigue-zague"));
        expect(Reading.translate("unknownMode","pt").equals("unknownMode"));
        expect(Reading.translate("homing","es").equals("Volviendo a la base"));
        JSONObject d=new JSONObject("{deviceId:'00000000-0000-0000-0000-000000000001',components:[{id:'main',capabilities:[{id:'robotCleanerMovement'}]},{id:'extra',capabilities:[{id:'refresh'}]}]}");
        Profile p=new Profile(d);expect(!p.refreshable());
        try{p.refreshBody();throw new AssertionError();}catch(IllegalStateException e){count++;}
        d.getJSONArray("components").getJSONObject(0).getJSONArray("capabilities").put(new JSONObject("{id:'refresh'}"));
        p=new Profile(d);expect(p.refreshable());
        JSONArray commands=new JSONObject(p.refreshBody()).getJSONArray("commands");
        expect(commands.length()==1);
        JSONObject c=commands.getJSONObject(0);
        expect(c.getString("component").equals("main")&&c.getString("command").equals("refresh")&&c.getString("capability").equals("refresh"));
        expect(Profile.accepted(new JSONObject("{results:[{status:'ACCEPTED'}]}")));
        expect(!Profile.accepted(new JSONObject("{results:[{status:'FAILED'}]}")));
        expect(!Profile.accepted(new JSONObject("{}")));
        expect(!new Profile(new JSONObject("{deviceId:'00000000-0000-0000-0000-000000000001',components:[{id:'main',capabilities:[{id:'refresh'}]}]}")).refreshable());
        System.out.println(count+" freshness and capability checks OK");
    }
}
