package rental.simulation;
import rental.domain.Resources;
import java.util.List;

public record SimulationResult(List<RequestRow> requests, List<ResourceRow> resources) {
    public SimulationResult { requests=List.copyOf(requests); resources=List.copyOf(resources); }
    public record RequestRow(int requestId,long arrival,String status,String rentalStatus,
                             Integer hostId,long waitMinutes,String reason,String quotedPrice) {}
    public record ResourceRow(long time,int hostId,Resources reserved,Resources capacity) {}
}
