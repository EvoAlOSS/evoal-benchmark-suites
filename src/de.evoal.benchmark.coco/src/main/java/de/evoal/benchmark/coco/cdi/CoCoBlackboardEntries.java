package de.evoal.benchmark.coco.cdi;

import de.evoal.core.api.board.BlackboardEntries;
import de.evoal.core.api.cdi.Commandline;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;


@ApplicationScoped
@Named("coco-entries")
public class CoCoBlackboardEntries implements BlackboardEntries {
    /**
     * The budget multiplier for cost calculation.
     */
    @Commandline(main = "coco-benchmark", name="coco:budget-multiplier", doc = "The maximal budget for evaluations done by an optimization algorithm equals 'dimension * budgetMultiplier'. Increase the budget multiplier value gradually to see how it affects the runtime.")
    public static final String BUDGET_MULTIPLIER = "coco:budget-multiplier";

    /**
     * The arff file to read.
     */
    @Commandline(main = {"coco-benchmark"}, name="coco:suites", doc = "A comma separated list of benchmarks to execute.")
    public static final String COCO_SUITES = "coco:suites";

    /**
     * Number of runs per problem.
     */
    @Commandline(main = "coco-benchmark", name="coco:runs-per-problem", doc = "Number of runs per benchmark problem.")
    public static final String RUNS_PER_PROBLEM = "coco:runs-per-problem";

    private CoCoBlackboardEntries() {}
}
