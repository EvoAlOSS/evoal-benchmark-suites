package de.evoal.benchmark.coco.main;

import de.evoal.benchmark.coco.binding.*;
import de.evoal.benchmark.coco.cdi.CoCoBlackboardEntries;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.cdi.Application;
import de.evoal.core.api.cdi.BlackboardValue;
import de.evoal.core.api.cdi.MainClass;
import lombok.extern.slf4j.Slf4j;

import javax.enterprise.context.ApplicationScoped;
import javax.enterprise.inject.Produces;
import javax.inject.Inject;
import javax.inject.Named;

@Slf4j
@ApplicationScoped
@Application(
        name = "list-coco-benchmark",
        documentation = "Prints information on existing CoCo benchmarks."
)
public class ListCoCoBenchmark implements MainClass {
    private final static String [] suites = {"bbob", "bbob-biobj", "bbob-largescale", "bbob-mixint", "bbob-constrained"};
    private final static String [] observers = {"bbob", "bbob", "bbob", "bbob", "bbob"};

    @Override
    public void run() {
        try {
            CocoJNI.cocoSetLogLevel("error");

            for(int i = 0; i < suites.length; ++i) {
                final String suiteName = suites[i];
                final String observerName = observers[i];
                System.out.println("Benchmark suite '" + suiteName + "':");

                final Suite suite = new Suite(suiteName, "", "");
                final Observer observer = new Observer(observerName, "");
                final Benchmark benchmark = new Benchmark(suite, observer);

                Problem currentProblem = benchmark.getNextProblem();
                while (currentProblem != null) {
                    final String problemName = currentProblem.getName();
                    final String problemId = currentProblem.getId();
                    final int inputDimensions = currentProblem.getDimension();
                    final int outputDimensions = currentProblem.getNumberOfObjectives();

                    System.out.println("  '" + problemName + "' (" + problemId + ") " + inputDimensions + " input dimensions and " + outputDimensions + " output dimensions.");

                    for(int index = 0; index < inputDimensions; ++index) {
                        System.out.println("      x:" + index + " [" + currentProblem.getSmallestValueOfInterest(index) + "," + currentProblem.getLargestValueOfInterest(index) + "]");
                    }

                    currentProblem = benchmark.getNextProblem();
                }

                benchmark.finalizeBenchmark();
            }
        } catch(final Exception e) {
            log.error("Failed to call CoCo.", e);
        }
    }
}
