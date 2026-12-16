package rental.domain;
import java.math.BigDecimal;
import java.math.RoundingMode;

public record Tariff(int id, String game, Resources resources, BigDecimal hourlyPrice, boolean active) {
    public Tariff {
        if (!resources.positive() || hourlyPrice.signum() <= 0)
            throw new IllegalArgumentException("Invalid tariff");
    }
    public BigDecimal quote(long minutes) {
        return hourlyPrice.multiply(BigDecimal.valueOf(minutes))
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }
}
