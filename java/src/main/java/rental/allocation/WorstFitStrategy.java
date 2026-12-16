package rental.allocation;
import rental.domain.*;
import java.util.*;

public final class WorstFitStrategy implements AllocationStrategy {
    @Override public Optional<Host> selectHost(List<Host> hosts, Resources required) {
        Host selected = null;
        for (Host host : hosts) {
            if (host.canHost(required) && (selected == null ||
                    host.getAvailable().ramMb() > selected.getAvailable().ramMb())) {
                selected = host;
            }
        }
        return Optional.ofNullable(selected);
    }
}
