package rental.io;
import com.fasterxml.jackson.databind.*;
import rental.domain.*;
import rental.simulation.Scenario;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

public final class ScenarioLoader {
    private ScenarioLoader() {}
    public static Scenario load(Path path) throws IOException {
        JsonNode root=new ObjectMapper().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).readTree(path.toFile());
        List<Scenario.HostSpec> hosts=new ArrayList<>();
        for (JsonNode h:array(root,"hosts")) hosts.add(new Scenario.HostSpec(id(h,"id"),flag(h,"active",true),resources(h,"capacity")));
        List<Tariff> tariffs=new ArrayList<>();
        for (JsonNode t:array(root,"tariffs")) {
            JsonNode price=t.required("hourly_price");
            if (!price.isNumber()) throw new IllegalArgumentException("Invalid price");
            tariffs.add(new Tariff(id(t,"id"),t.path("game").asText(""),resources(t,"resources"),price.decimalValue(),flag(t,"active",true)));
        }
        List<Scenario.RequestSpec> requests=new ArrayList<>();
        for (JsonNode r:array(root,"requests")) requests.add(new Scenario.RequestSpec(id(r,"id"),id(r,"tariff_id"),
                integer(r.required("arrival")),integer(r.required("duration")),flag(r,"fail_start",false)));
        return new Scenario(integer(root.required("retry_minutes")),integer(root.required("max_wait_minutes")),hosts,tariffs,requests);
    }
    private static JsonNode array(JsonNode n,String key) {
        JsonNode a=n.required(key);
        if (!a.isArray()) throw new IllegalArgumentException("Expected array: "+key);
        return a;
    }
    private static long integer(JsonNode n) {
        if (!n.isIntegralNumber() || !n.canConvertToLong()) throw new IllegalArgumentException("Expected integer");
        return n.longValue();
    }
    private static int id(JsonNode n,String key) { return Math.toIntExact(integer(n.required(key))); }
    private static boolean flag(JsonNode n,String key,boolean fallback) {
        if (!n.has(key)) return fallback;
        if (!n.get(key).isBoolean()) throw new IllegalArgumentException("Expected boolean: "+key);
        return n.get(key).booleanValue();
    }
    private static Resources resources(JsonNode n,String key) {
        JsonNode a=array(n,key);
        if (a.size()!=3) throw new IllegalArgumentException("Expected 3 resources");
        return new Resources(Math.toIntExact(integer(a.get(0))),integer(a.get(1)),integer(a.get(2)));
    }
}
