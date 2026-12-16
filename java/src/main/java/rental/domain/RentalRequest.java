package rental.domain;
import java.math.BigDecimal;

public final class RentalRequest {
    public enum Status { CREATED, WAITING, ACCEPTED, REJECTED }
    private final int id;
    private final Tariff tariff;
    private final long arrival, duration;
    private final boolean failStart;
    private final BigDecimal price;
    private Status status = Status.CREATED;
    private long deadline, processed;
    private String reason = "";
    public RentalRequest(int id, Tariff tariff, long arrival, long duration, boolean failStart) {
        if (arrival < 0 || duration <= 0) throw new IllegalArgumentException("Invalid arrival or duration");
        this.id=id; this.tariff=tariff; this.arrival=arrival; this.duration=duration;
        this.failStart=failStart; this.price=tariff.quote(duration);
    }
    public int id() { return id; }
    public Tariff tariff() { return tariff; }
    public long arrival() { return arrival; }
    public long duration() { return duration; }
    public boolean failStart() { return failStart; }
    public BigDecimal price() { return price; }
    public Status status() { return status; }
    public long deadline() { return deadline; }
    public long processed() { return processed; }
    public String reason() { return reason; }
    public void enqueue(long now, long maxWait) {
        if (status != Status.CREATED) throw new IllegalStateException("Already processed");
        deadline=Math.addExact(now,maxWait); status=Status.WAITING;
    }
    public void accept(long now) { complete(Status.ACCEPTED,now,""); }
    public void reject(long now, String reason) { complete(Status.REJECTED,now,reason); }
    private void complete(Status result,long now,String reason) {
        if (status != Status.CREATED && status != Status.WAITING) throw new IllegalStateException("Already processed");
        status=result; processed=now; this.reason=reason;
    }
    public void markStartFailed() {
        if (status != Status.ACCEPTED) throw new IllegalStateException("Not accepted");
        reason="START_FAILED";
    }
}
