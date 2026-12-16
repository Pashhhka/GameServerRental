package rental.simulation;
import rental.allocation.AllocationStrategy;
import rental.domain.*;
import rental.infrastructure.ServerProvisioner;
import rental.service.RentalService;
import rental.simulation.SimulationEvent.Kind;
import java.util.*;

public final class Simulator {
    private final Scenario config;
    private final List<Host> hosts;
    private final Map<Integer,RentalRequest> requests=new LinkedHashMap<>();
    private final Deque<RentalRequest> waiting=new ArrayDeque<>();
    private final PriorityQueue<SimulationEvent> events=new PriorityQueue<>();
    private final List<SimulationResult.ResourceRow> snapshots=new ArrayList<>();
    private final RentalService rentals;
    private long now, serial;
    private boolean retryPending, executed;

    public Simulator(Scenario config, AllocationStrategy strategy, ServerProvisioner provisioner) {
        this.config=config;
        hosts=config.hosts().stream().sorted(Comparator.comparingInt(Scenario.HostSpec::id))
                .map(h->new Host(h.id(),h.active(),h.capacity())).toList();
        Map<Integer,Tariff> tariffs=new HashMap<>();
        config.tariffs().forEach(t->tariffs.put(t.id(),t));
        for (Scenario.RequestSpec r:config.requests())
            requests.put(r.id(),new RentalRequest(r.id(),tariffs.get(r.tariffId()),r.arrival(),r.duration(),r.failStart()));
        rentals=new RentalService(hosts,strategy,provisioner);
    }
    private void schedule(long time, Kind kind, Integer id) {
        events.add(new SimulationEvent(time,kind,serial++,id));
    }
    private void cleanHead() {
        while (!waiting.isEmpty() && waiting.peek().status()!=RentalRequest.Status.WAITING) waiting.remove();
    }
    private boolean allocate(RentalRequest request) {
        Optional<Rental> rental=rentals.allocate(request,now);
        rental.filter(r->r.status()==Rental.Status.ACTIVE)
                .ifPresent(r->schedule(r.ends(),Kind.FINISH,request.id()));
        return rental.isPresent();
    }
    private void ensureRetry() {
        cleanHead();
        if (!waiting.isEmpty() && !retryPending) {
            schedule(Math.addExact(now,config.retryMinutes()),Kind.RETRY,null);
            retryPending=true;
        }
    }
    private void processQueue() {
        cleanHead();
        while (!waiting.isEmpty()) {
            RentalRequest request=waiting.peek();
            if (now>=request.deadline()) request.reject(now,"TIMEOUT");
            else if (!allocate(request)) break;
            waiting.remove();
            cleanHead();
        }
    }
    private void arrival(RentalRequest request) {
        cleanHead();
        if (!request.tariff().active()) request.reject(now,"INACTIVE_TARIFF");
        else if (!waiting.isEmpty() || !allocate(request)) {
            request.enqueue(now,config.maxWaitMinutes());
            waiting.add(request);
            schedule(request.deadline(),Kind.EXPIRE,request.id());
            ensureRetry();
        }
    }
    private void snapshot() {
        for (Host host:hosts) snapshots.add(new SimulationResult.ResourceRow(now,host.getId(),
                host.getCapacity().subtract(host.getAvailable()),host.getCapacity()));
    }
    public SimulationResult run() {
        if (executed) throw new IllegalStateException("Create a new simulator for each run");
        executed=true;
        requests.values().stream().sorted(Comparator.comparingLong(RentalRequest::arrival)
                .thenComparingInt(RentalRequest::id)).forEach(r->schedule(r.arrival(),Kind.ARRIVAL,r.id()));
        snapshot();
        while (!events.isEmpty()) {
            SimulationEvent event=events.remove();
            RentalRequest request=requests.get(event.requestId());
            if (event.kind()==Kind.EXPIRE && request.status()!=RentalRequest.Status.WAITING) continue;
            if (event.kind()==Kind.RETRY) {
                retryPending=false;
                cleanHead();
                if (waiting.isEmpty()) continue;
            }
            now=event.time();
            switch (event.kind()) {
                case ARRIVAL -> arrival(request);
                case EXPIRE -> { request.reject(now,"TIMEOUT"); cleanHead(); }
                case RETRY -> { processQueue(); ensureRetry(); }
                case FINISH -> rentals.finish(event.requestId(),now);
            }
            snapshot();
        }
        List<SimulationResult.RequestRow> rows=new ArrayList<>();
        for (RentalRequest request:requests.values()) {
            Rental rental=rentals.find(request.id());
            rows.add(new SimulationResult.RequestRow(request.id(),request.arrival(),request.status().name(),
                    rental==null?"":rental.status().name(),rental==null?null:rental.server().host().getId(),
                    request.processed()-request.arrival(),request.reason(),request.price().toPlainString()));
        }
        return new SimulationResult(rows,snapshots);
    }
}
