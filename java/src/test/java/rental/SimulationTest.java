package rental;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import rental.domain.*;
import rental.allocation.*;
import rental.infrastructure.SimulatedProvisioner;
import rental.simulation.*;
import rental.io.ScenarioLoader;
import java.nio.file.Path;
import java.util.List;

class SimulationTest {
    @Test void strategies() {
        var hosts=List.of(new Host(1,true,new Resources(4,8,100)),new Host(2,true,new Resources(4,6,100)),new Host(3,true,new Resources(4,12,100)));
        var needed=new Resources(2,4,10);
        assertEquals(1,new FirstFitStrategy().selectHost(hosts,needed).orElseThrow().getId());
        assertEquals(2,new BestFitStrategy().selectHost(hosts,needed).orElseThrow().getId());
        assertEquals(3,new WorstFitStrategy().selectHost(hosts,needed).orElseThrow().getId());
        assertTrue(new FirstFitStrategy().selectHost(hosts,new Resources(5,4,10)).isEmpty());
    }
    @Test void fifoAndFailure() throws Exception {
        var config=ScenarioLoader.load(Path.of("../scenarios/example.json"));
        var result=run(config,new FirstFitStrategy());
        assertEquals("TIMEOUT",result.requests().get(3).reason());
        assertEquals(20,result.requests().get(3).waitMinutes());
        assertEquals(19,result.requests().get(4).waitMinutes());
        assertEquals("FAILED",result.requests().get(5).rentalStatus());
        assertTrue(result.resources().stream().allMatch(r->r.capacity().fits(r.reserved())));
        assertTrue(result.resources().subList(result.resources().size()-config.hosts().size(),result.resources().size()).stream().allMatch(r->r.reserved().equals(new Resources(0,0,0))));
    }
    @Test void deadlineBeforeRetry() throws Exception {
        var base=ScenarioLoader.load(Path.of("../scenarios/example.json"));
        var scenario=new Scenario(5,20,List.of(new Scenario.HostSpec(1,true,new Resources(2,4096,20480))),base.tariffs(),
                List.of(new Scenario.RequestSpec(1,1,0,20,false),new Scenario.RequestSpec(2,1,0,1,false)));
        assertEquals("TIMEOUT",run(scenario,new FirstFitStrategy()).requests().get(1).reason());
    }
    @Test void deterministic() throws Exception {
        var config=ScenarioLoader.load(Path.of("../scenarios/example.json"));
        assertEquals(run(config,new BestFitStrategy()),run(config,new BestFitStrategy()));
    }
    private SimulationResult run(Scenario config,AllocationStrategy strategy) {
        return new Simulator(config,strategy,new SimulatedProvisioner()).run();
    }
}
