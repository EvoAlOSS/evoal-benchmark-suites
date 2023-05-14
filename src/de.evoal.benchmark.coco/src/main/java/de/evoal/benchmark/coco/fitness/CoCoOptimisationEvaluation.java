package de.evoal.benchmark.coco.fitness;

import de.evoal.benchmark.coco.binding.*;
import de.evoal.core.api.optimisation.OptimisationFunction;
import de.evoal.core.api.properties.Properties;
import de.evoal.core.api.utils.InitializationException;
import de.evoal.core.api.utils.LanguageHelper;
import de.evoal.languages.model.base.Instance;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import javax.enterprise.context.Dependent;
import javax.inject.Inject;
import javax.inject.Named;
import java.io.ObjectStreamException;
import java.util.Arrays;

@Named("coco-fitness")
@Dependent
@Slf4j
public class CoCoOptimisationEvaluation implements OptimisationFunction {
    @Inject
    private LanguageHelper helper;

    //@Inject @Named("coco-benchmark")
    private Problem problem;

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
        try {
            final String observerName = suiteName; // Documentation states it must be the same
            final String observerOptions = "result_folder: evoal_on_" + suiteName + " "
                    + "algorithm_name: EvoAl "
                    + "algorithm_info: \"A simple random search algorithm\"";

            final Suite suite = new Suite(suiteName, suiteYear, suiteOptions);
            final Observer observer = new Observer(observerName, observerOptions);
            final Benchmark benchmark = new Benchmark(suite, observer);

            problem = benchmark.getNextProblem();

            if (problem == null) {
                throw new InitializationException("Cannot find benchmark problem.");
            }

            final String problemName = problem.getName();
            final int inputDimensions = problem.getDimension();
            final int outputDimensions = problem.getNumberOfObjectives();

            log.info("Evaluating problem '{}' with a {}-dimensional search space and a {}-dimensional optimisation space.", problemName, inputDimensions, outputDimensions);
        } catch (final Exception e) {
            throw  new InitializationException("Unable to initialise 'coco-benchmark'.", e);
        }
    }
}
