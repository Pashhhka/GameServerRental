package rental.domain;

public final class GameServer {
    public enum Status { DEPLOYING, RUNNING, STOPPED, FAILED }
    private final Host host;
    private Status status=Status.DEPLOYING;
    public GameServer(Host host) { this.host=host; }
    public Host host() { return host; }
    public Status status() { return status; }
    public void started(boolean success) {
        if (status != Status.DEPLOYING) throw new IllegalStateException("Not deploying");
        status=success?Status.RUNNING:Status.FAILED;
    }
    public void stop() {
        if (status != Status.RUNNING) throw new IllegalStateException("Not running");
        status=Status.STOPPED;
    }
}
