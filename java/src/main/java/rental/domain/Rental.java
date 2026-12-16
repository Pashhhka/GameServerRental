package rental.domain;

public final class Rental {
    public enum Status { PREPARING, ACTIVE, COMPLETED, FAILED }
    private final RentalRequest request;
    private final GameServer server;
    private final Resources reserved;
    private Status status=Status.PREPARING;
    private Long started, ends, finished;
    public Rental(RentalRequest request, GameServer server, Resources reserved) {
        this.request=request; this.server=server; this.reserved=reserved;
    }
    public RentalRequest request() { return request; }
    public GameServer server() { return server; }
    public Resources reserved() { return reserved; }
    public Status status() { return status; }
    public Long started() { return started; }
    public Long ends() { return ends; }
    public Long finished() { return finished; }
    public void activate(long now) {
        if (status != Status.PREPARING || server.status()!=GameServer.Status.RUNNING) throw new IllegalStateException();
        started=now; ends=Math.addExact(now,request.duration()); status=Status.ACTIVE;
    }
    public void fail(long now) {
        if (status!=Status.PREPARING || server.status()!=GameServer.Status.FAILED) throw new IllegalStateException();
        finished=now; status=Status.FAILED;
    }
    public void complete(long now) {
        if (status!=Status.ACTIVE || now<ends || server.status()!=GameServer.Status.STOPPED) throw new IllegalStateException();
        finished=now; status=Status.COMPLETED;
    }
}
