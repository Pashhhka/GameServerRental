package rental.infrastructure;
import rental.domain.GameServer;
import rental.domain.RentalRequest;

public final class SimulatedProvisioner implements ServerProvisioner {
    @Override public boolean start(GameServer server, RentalRequest request) {
        return !request.failStart();
    }
    @Override public void stop(GameServer server) { /* no real infrastructure */ }
}
