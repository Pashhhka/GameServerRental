package rental.io;
import rental.simulation.SimulationResult;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class CsvExporter {
    private CsvExporter() {}
    public static void write(Path dir,String strategy,SimulationResult result) throws IOException {
        Files.createDirectories(dir);
        List<String> requests=new ArrayList<>();
        requests.add("request_id,arrival,status,rental_status,host_id,wait_minutes,reason,quoted_price");
        for (var r:result.requests()) requests.add(row(r.requestId(),r.arrival(),r.status(),r.rentalStatus(),r.hostId(),r.waitMinutes(),r.reason(),r.quotedPrice()));
        List<String> resources=new ArrayList<>();
        resources.add("time,host_id,reserved_cpu,reserved_ram,reserved_disk,capacity_cpu,capacity_ram,capacity_disk");
        for (var r:result.resources()) resources.add(row(r.time(),r.hostId(),r.reserved().cpu(),r.reserved().ramMb(),r.reserved().diskMb(),r.capacity().cpu(),r.capacity().ramMb(),r.capacity().diskMb()));
        if (requests.size()>1) Files.writeString(dir.resolve(strategy+"_requests.csv"),String.join("\r\n",requests)+"\r\n",StandardCharsets.UTF_8);
        Files.writeString(dir.resolve(strategy+"_resources.csv"),String.join("\r\n",resources)+"\r\n",StandardCharsets.UTF_8);
    }
    private static String row(Object... values) {
        StringJoiner line=new StringJoiner(",");
        for (Object value:values) {
            String s=value==null?"":value.toString();
            if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) s="\""+s.replace("\"","\"\"")+"\"";
            line.add(s);
        }
        return line.toString();
    }
}
