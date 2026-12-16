package rental.domain;

public final class Host {
    private final int id;
    private final boolean active;
    private final Resources capacity;
    private Resources available;

    public Host(int id, boolean active, Resources capacity) {
        if (!capacity.positive()) throw new IllegalArgumentException("Invalid host capacity");
        this.id=id; this.active=active; this.capacity=capacity; this.available=capacity;
    }
    public int getId() { return id; }
    public Resources getCapacity() { return capacity; }
    public Resources getAvailable() { return available; }
    public boolean canHost(Resources required) { return active && available.fits(required); }
    public void reserve(Resources required) {
        if (!required.positive() || !canHost(required)){
            throw new IllegalArgumentException("Invalid reservation");
        }
        available = available.subtract(required);
    }
    public void release(Resources required) {
        if (!required.positive()) throw new IllegalArgumentException("Invalid release");
        Resources updated = available.add(required);
        if (!capacity.fits(updated)) throw new IllegalArgumentException("Invalid release");
        available = updated;
    }
}
