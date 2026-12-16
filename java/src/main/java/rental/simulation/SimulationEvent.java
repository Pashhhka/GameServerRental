package rental.simulation;

public record SimulationEvent(long time, Kind kind, long serial, Integer requestId)
        implements Comparable<SimulationEvent> {
    public enum Kind { FINISH, EXPIRE, ARRIVAL, RETRY }
    @Override public int compareTo(SimulationEvent other) {
        int c=Long.compare(time,other.time);
        if (c==0) c=kind.compareTo(other.kind);
        if (c==0) c=Long.compare(serial,other.serial);
        return c;
    }
}
