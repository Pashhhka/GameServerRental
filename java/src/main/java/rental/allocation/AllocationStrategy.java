package rental.allocation;
import rental.domain.*;
import java.util.List;
import java.util.Optional;

public interface AllocationStrategy {
    Optional<Host> selectHost(List<Host> hosts, Resources required);
}
