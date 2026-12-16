package rental.service;
import rental.allocation.AllocationStrategy;
import rental.domain.*;
import rental.infrastructure.ServerProvisioner;
import java.util.*;

public final class RentalService {
    private final List<Host> hosts;
    private final AllocationStrategy strategy;
    private final ServerProvisioner provisioner;
    private final Map<Integer,Rental> rentals = new HashMap<>();
    public RentalService(List<Host> hosts, AllocationStrategy strategy, ServerProvisioner provisioner) {
        this.hosts=hosts; this.strategy=strategy; this.provisioner=provisioner;
    }
    public Optional<Rental> allocate(RentalRequest request, long now) {
        Resources required=request.tariff().resources();
        Optional<Host> choice=strategy.selectHost(hosts,required);
        if (choice.isEmpty()) return Optional.empty();
        Host host=choice.get();
        host.reserve(required);
        request.accept(now);
        GameServer server=new GameServer(host);
        Rental rental=new Rental(request,server,required);
        rentals.put(request.id(),rental);
        boolean success=provisioner.start(server,request);
        server.started(success);
        if (success) {
            rental.activate(now);
        } else {
            rental.fail(now);
            request.markStartFailed();
            host.release(required);
        }
        return Optional.of(rental);
    }
    public void finish(int id,long now) {
        Rental rental=rentals.get(id);
        provisioner.stop(rental.server());
        rental.server().stop();
        rental.server().host().release(rental.reserved());
        rental.complete(now);
    }
    public Rental find(int id) { return rentals.get(id); }
}
