package rental.allocation;
import rental.domain.*;
import java.util.*;

public final class FirstFitStrategy 
    implements AllocationStrategy {
    @Override public Optional<Host> selectHost(List<Host> hosts,
        Resources required) {
        for (Host host : hosts) {
            if (host.canHost(required)){
                return Optional.of(host);
            }
        }
        return Optional.empty();
    }
}
