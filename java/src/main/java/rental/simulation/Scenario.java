package rental.simulation;
import rental.domain.*;
import java.util.*;

public record Scenario(long retryMinutes, long maxWaitMinutes, List<HostSpec> hosts,
                       List<Tariff> tariffs, List<RequestSpec> requests) {
    public record HostSpec(int id, boolean active, Resources capacity) {}
    public record RequestSpec(int id, int tariffId, long arrival, long duration, boolean failStart) {}
    public Scenario {
        hosts=List.copyOf(hosts); tariffs=List.copyOf(tariffs); requests=List.copyOf(requests);
        if (retryMinutes<=0 || maxWaitMinutes<=0 || hosts.isEmpty()) throw new IllegalArgumentException("Invalid scenario");
        if (hosts.stream().map(HostSpec::id).distinct().count()!=hosts.size()
                || tariffs.stream().map(Tariff::id).distinct().count()!=tariffs.size()
                || requests.stream().map(RequestSpec::id).distinct().count()!=requests.size())
            throw new IllegalArgumentException("Duplicate identifiers");
        Set<Integer> tariffIds=new HashSet<>();
        for (Tariff tariff:tariffs) tariffIds.add(tariff.id());
        for (HostSpec h:hosts) if (!h.capacity().positive()) throw new IllegalArgumentException("Invalid host capacity");
        for (RequestSpec r:requests) if (!tariffIds.contains(r.tariffId()) || r.arrival()<0 || r.duration()<=0)
            throw new IllegalArgumentException("Invalid request");
    }
}
