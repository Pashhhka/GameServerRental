package rental.domain;

public record Resources(int cpu, long ramMb, long diskMb) {
    public Resources {
        if (cpu < 0 || ramMb < 0 || diskMb < 0)
            throw new IllegalArgumentException("Negative resources");
    }
    public boolean positive() { return cpu > 0 && ramMb > 0 && diskMb > 0; }
    public boolean fits(Resources required) {
        return cpu >= required.cpu && ramMb >= required.ramMb && diskMb >= required.diskMb;
    }
    public Resources subtract(Resources r) {
        if (!fits(r)) throw new IllegalArgumentException("Insufficient resources");
        return new Resources(cpu-r.cpu, ramMb-r.ramMb, diskMb-r.diskMb);
    }
    public Resources add(Resources r) {
        return new Resources(Math.addExact(cpu,r.cpu), Math.addExact(ramMb,r.ramMb),
                Math.addExact(diskMb,r.diskMb));
    }
}
