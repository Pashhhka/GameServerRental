package rental;
import rental.allocation.*;
import rental.infrastructure.SimulatedProvisioner;
import rental.io.*;
import rental.simulation.*;
import java.nio.file.Path;

public final class Main {
    public static void main(String[] args) throws Exception {
        if (args.length!=1 && args.length!=3 || args.length==3 && !args[1].equals("--output"))
            throw new IllegalArgumentException("Usage: <scenario.json> [--output <directory>]");
        Scenario scenario=ScenarioLoader.load(Path.of(args[0]));
        Path output=args.length==3?Path.of(args[2]):Path.of("../results/java");
        String[] names={"first","best","worst"};
        AllocationStrategy[] strategies={new FirstFitStrategy(),new BestFitStrategy(),new WorstFitStrategy()};
        for (int i=0;i<names.length;i++) {
            var result=new Simulator(scenario,strategies[i],new SimulatedProvisioner()).run();
            CsvExporter.write(output,names[i],result);
            System.out.printf("%s completed: %d rejected: %d%n",names[i],
                    result.requests().stream().filter(r->r.rentalStatus().equals("COMPLETED")).count(),
                    result.requests().stream().filter(r->r.status().equals("REJECTED")).count());
        }
    }
}
