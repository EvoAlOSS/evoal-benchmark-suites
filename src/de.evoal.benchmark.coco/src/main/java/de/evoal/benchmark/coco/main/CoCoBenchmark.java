package de.evoal.benchmark.coco.main;

import de.evoal.benchmark.coco.binding.*;
import de.evoal.benchmark.coco.cdi.CoCoBlackboardEntries;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.cdi.Application;
import de.evoal.core.api.cdi.BlackboardValue;
import de.evoal.core.api.cdi.MainClass;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@ApplicationScoped
@Application(
        name = "coco-benchmark",
        documentation = "Runs the CoCo benchmark using a given algorithm."
)
public class CoCoBenchmark implements MainClass {
    @Inject
    @BlackboardValue(CoCoBlackboardEntries.BUDGET_MULTIPLIER)
    private int budgetMultiplier;

    @Inject @BlackboardValue(CoCoBlackboardEntries.COCO_SUITES)
    private String cocoSuites;

    @Inject @BlackboardValue(CoreBlackboardEntries.LOGGING_LEVEL)
    private String loggingLevel;

    @Inject @BlackboardValue(CoCoBlackboardEntries.RUNS_PER_PROBLEM)
    private int runsPerProblem;
    private Problem currentProblem;

    @Override
    public void run() {
        try {
            CocoJNI.cocoSetLogLevel(loggingLevel == null ? "warn" : loggingLevel.toLowerCase());

            final String [] suiteNames = cocoSuites.split(",");
            for(final String suiteName : suiteNames) {
                log.info("Running CoCo suite '{}'.", suiteName);

                final String observerName = suiteName; // Documentation states it must be the same
                final String observerOptions = "result_folder: evoal_on_" + suiteName + " "
                        + "algorithm_name: EvoAl "
                        + "algorithm_info: \"A simple random search algorithm\"";




                final Suite suite = new Suite(suiteName, "", "");
                final Observer observer = new Observer(observerName, observerOptions);
                final Benchmark benchmark = new Benchmark(suite, observer);
                final Timing timing = new Timing();

                currentProblem = benchmark.getNextProblem();
                while (currentProblem != null) {
                    final String problemName = currentProblem.getName();
                    final int inputDimensions = currentProblem.getDimension();
                    final int outputDimensions = currentProblem.getNumberOfObjectives();

                    log.info("Evaluating problem '{}' with a {}-dimensional search space and a {}-dimensional optimisation space.", problemName, inputDimensions, outputDimensions);

                    /* Run the algorithm at least once */
                    for (int run = 0; run < runsPerProblem; run++) {long evaluationsDone = currentProblem.getEvaluations() + currentProblem.getEvaluationsConstraints();
                        long evaluationsRemaining = (long) (inputDimensions * budgetMultiplier) - evaluationsDone;

                        /* Break the loop if the target was hit or there are no more remaining evaluations */
                        if (currentProblem.isFinalTargetHit() || (evaluationsRemaining <= 0))
                            break;

                        /* Call the optimization algorithm for the remaining number of evaluations */
                        /*
                        myRandomSearch(evaluateFunction,
                                dimension,
                                PROBLEM.getNumberOfObjectives(),
                                PROBLEM.getNumberOfConstraints(),
                                PROBLEM.getSmallestValuesOfInterest(),
                                PROBLEM.getLargestValuesOfInterest(),
                                PROBLEM.getNumberOfIntegerVariabls(),
                                evaluationsRemaining,
                                randomGenerator);
                        */

                        /* Break the loop if the algorithm performed no evaluations or an unexpected thing happened */
                        if (currentProblem.getEvaluations() == evaluationsDone) {
                            log.warn("Budget has not been exhausted ({}/{} evaluations done).", evaluationsDone, inputDimensions * budgetMultiplier);
                            break;
                        } else if (currentProblem.getEvaluations() < evaluationsDone) {
                            log.error("Something unexpected happened - function evaluations were decreased!");
                        }
                    }

                    /* Keep track of time */
                    timing.timeProblem(currentProblem);

                    currentProblem = benchmark.getNextProblem();
                }

                /* Output the timing data */
                timing.output();

                benchmark.finalizeBenchmark();

            }

        } catch(final Exception e) {
            log.error("Failed to execute CoCo benchmark.", e);
        }
    }

    @Produces
    @ApplicationScoped @Named("coco-benchmark")
    public Problem create() {
        return currentProblem;
    }
}
