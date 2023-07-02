package de.evoal.benchmark.coco.fitness;

import de.evoal.benchmark.coco.binding.*;
import de.evoal.core.api.optimisation.OptimisationFunction;
import de.evoal.core.api.properties.Properties;
import de.evoal.core.api.utils.InitializationException;
import de.evoal.core.api.utils.LanguageHelper;
import de.evoal.languages.model.base.Instance;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import javax.enterprise.context.ApplicationScoped;
import javax.enterprise.context.Dependent;
import javax.inject.Inject;
import javax.inject.Named;
import java.io.ObjectStreamException;
import java.util.Arrays;
import java.util.Objects;

@Named("coco-fitness")
@Dependentde.evoal.benchmark.coco/src/main/java/de/evoal/benchmark/coco/fitness/CoCoOptimisationEvaluation.java 
@Slf4j
public class CoCoOptimisationEvaluation implements OptimisationFunction {
    @Inject
    private LanguageHelper helper;

    //@Inject @Named("coco-benchmark")

    private static Benchmark benchmark;
    private static Problem problem;

    private String suiteName = null;
    private String suiteYear = null;
    private String suiteOptions = null;

    public CoCoOptimisationEvaluation() {
        System.err.println("XXXXX Creating");
    }

    /**
     * {@inheritDoc}
     *
     * This function needs to be synchronised since EvoAl is using multi-threading but
     *   Coco does not support it. Without synchronisation, using Coco will result in
     *   a runtime error.
     */
    @Override
    public synchronized double[] evaluate(final Properties candidate) {
        return  problem.evaluateFunction(candidate.getValuesAsDouble());
    }

    @SneakyThrows
    @Override
    public OptimisationFunction init(final Instance config) {
        log.info("Initialising CoCoOptimisation.");

        final String suiteName = helper.lookup(config, "suite-name");
        final String suiteYear = helper.lookup(config, "suite-year");
        final String suiteOptions = helper.lookup(config, "suite-options");

        if(suiteYear == null || suiteOptions == null) {
            fetchProblemInstance();
        } else {
            createProblemInstance(suiteName, suiteYear, suiteOptions);
        }

        return this;
    }

    private void fetchProblemInstance() throws InitializationException {
        throw new InitializationException("Usage of external problem instance is not yet implemented");
    }

    private void createProblemInstance(final String suiteName, final String suiteYear, final String suiteOptions) throws InitializationException {
        log.info("Creating problem instance for suite {} in year {} with options '{}'.", suiteName, suiteYear, suiteOptions);

        try {
            if(!Objects.equals(this.suiteName, suiteName)
                    || !Objects.equals(this.suiteYear, suiteYear)
                    || !Objects.equals(this.suiteOptions, suiteOptions)
                ) {
                if(benchmark != null) {
                    benchmark.finalizeBenchmark();
                    benchmark = null;
                    problem = null;
                }
            }

            final String observerName = suiteName; // Documentation states it must be the same
            final String observerOptions = "result_folder: evoal_on_" + suiteName + " "
                    + "algorithm_name: EvoAl "
                    + "algorithm_info: \"A simple random search algorithm\"";

            System.err.println("1");
            final Suite suite = new Suite(suiteName, suiteYear, suiteOptions);
            System.err.println("2");
            final Observer observer = new Observer(observerName, observerOptions);
            System.err.println("3");
            benchmark = new Benchmark(suite, observer);
            System.err.println("4");

            problem = benchmark.getNextProblem();
            System.err.println("5");

            if (problem == null) {
                throw new InitializationException("Cannot find benchmark problem.");
            }

            System.err.println("6");
            final String problemName = problem.getName();
            final int inputDimensions = problem.getDimension();
            final int outputDimensions = problem.getNumberOfObjectives();

            log.info("Evaluating problem '{}' with a {}-dimensional search space and a {}-dimensional optimisation space.", problemName, inputDimensions, outputDimensions);
        } catch (final Exception e) {
            System.err.println("foobar");
            throw  new InitializationException("Unable to initialise 'coco-benchmark'.", e);
        }
    }
}
