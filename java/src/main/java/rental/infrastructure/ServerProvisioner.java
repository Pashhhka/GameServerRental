package rental.infrastructure;
import rental.domain.GameServer;
import rental.domain.RentalRequest;

public interface ServerProvisioner {
    boolean start(GameServer server, RentalRequest request);
    void stop(GameServer server);
}
