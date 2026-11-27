package de.evoal.benchmark.coco.experiment;

import java.io.File;
import java.util.Arrays;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.inject.Provider;

import de.evoal.benchmark.coco.binding.Benchmark;
import de.evoal.benchmark.coco.binding.CocoJNI;
import de.evoal.benchmark.coco.binding.Observer;
import de.evoal.benchmark.coco.binding.Problem;
import de.evoal.benchmark.coco.binding.Suite;
import de.evoal.benchmark.coco.main.CocoExperimentState;
import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.Application;
import de.evoal.core.api.cdi.MainClass;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.run.RunParameters;
import de.evoal.optimisation.api.run.SearchRunner;

import lombok.extern.slf4j.Slf4j;

/**
 * The COCO experiment: runs one algorithm configuration per dimension for every problem of a COCO
 *   suite in that dimension, in one process with one COCO observer, so that COCO's post-processing
 *   (cocopp) gets the data of the whole experiment in one folder ({@code exdata/<result folder>}).
 * <p>
 * The configurations are for the problems of the dimensions
 *   ({@code de.evoal.benchmark.coco.bbob.d<D>.'bbob-d<D>'}), which evaluate the problem the
 *   experiment currently runs ('coco-experiment-problem'). Every problem gets one run with its own
 *   run number, so its own random numbers; the budget is the configuration's (COCO's convention: a
 *   multiple of the dimension, 'evaluation-budget'). The outputs of EvoAl's statistics writers go to
 *   {@code <output folder>/<configuration>/<problem id>}.
 */
@Application(
        name = "coco-experiment",
        documentation = """
Runs a COCO experiment: one algorithm configuration per dimension for every problem
of a COCO suite (default: bbob) in that dimension, with COCO's observer, whose data
(exdata/<coco:result-folder>) cocopp reads. The configurations are passed as
coco:configurations (comma-separated OL files).
""")
@ApplicationScoped
@Slf4j
public class CocoExperiment implements MainClass {
    @Inject
    private Blackboard board;

    @Inject
    private SearchRunner runner;

    @Inject
    private CocoExperimentState state;

    @Inject @Named("search-space")
    private Provider<Space> searchSpace;

    @Override
    public void run() {
        final List<String> configurations = Arrays.stream(board.<String>get(CocoBlackboardEntries.CONFIGURATIONS).split(","))
                                                  .map(String::trim)
                                                  .filter(file -> !file.isEmpty())
                                                  .toList();
        final String suiteName = valueOr(CocoBlackboardEntries.SUITE, "bbob");
        final String suiteInstance = valueOr(CocoBlackboardEntries.SUITE_INSTANCE, "");
        final String suiteOptions = valueOr(CocoBlackboardEntries.SUITE_OPTIONS, "");
        final File outputFolder = new File(board.<Object>get(OptimisationBlackboardEntries.EVALUATION_OUTPUT_FOLDER).toString());

        final String observerOptions = "result_folder: " + valueOr(CocoBlackboardEntries.RESULT_FOLDER, "evoal")
                + " algorithm_name: " + quoted(valueOr(CocoBlackboardEntries.ALGORITHM_NAME, "EvoAl"))
                + " algorithm_info: " + quoted(valueOr(CocoBlackboardEntries.ALGORITHM_INFO, ""));

        try {
            CocoJNI.cocoSetLogLevel("warning");
            final Observer observer = new Observer(suiteName, observerOptions);

            long runCounter = 0;
            for (final String configurationFile : configurations) {
                runCounter = runConfiguration(configurationFile, suiteName, suiteInstance, suiteOptions, observer, outputFolder, runCounter);
            }

            observer.finalizeObserver();
        } catch (final Exception e) {
            throw new IllegalStateException("The COCO experiment failed.", e);
        } finally {
            state.setCurrent(null);
        }
    }

    /**
     * Runs the configuration for every problem of the suite in its dimension. The runs of a
     *   configuration form one evaluation whose output folder is the folder of the
     *   configuration; every run writes into the folder of its problem.
     *
     * @return the run counter after the runs
     */
    private long runConfiguration(final String configurationFile,
                                  final String suiteName,
                                  final String suiteInstance,
                                  final String suiteOptions,
                                  final Observer observer,
                                  final File outputFolder,
                                  final long firstRun) throws Exception {
        final OptimisationModule configuration = runner.setUp(configurationFile);
        final int dimension = searchSpace.get().size();
        final File configurationFolder = new File(outputFolder, new File(configurationFile).getName().split("\\.")[0]);

        log.info("Running {} for the problems of the COCO suite '{}' in dimension {}.", configurationFile, suiteName, dimension);

        final Suite suite = new Suite(suiteName, suiteInstance, ("dimensions: " + dimension + " " + suiteOptions).trim());
        final Benchmark benchmark = new Benchmark(suite, observer);

        final long[] run = { firstRun };
        runner.evaluate(configurationFolder, () -> {
            for (Problem problem = benchmark.getNextProblem(); problem != null; problem = benchmark.getNextProblem()) {
                log.info("Running problem {} ({}), run {}.", problem.getId(), problem.getName(), run[0]);

                state.setCurrent(problem);
                runner.run(configuration, RunParameters.single(run[0]++, new File(configurationFolder, problem.getId())));

                log.info("Problem {}: {} evaluations, final target {}.", problem.getId(), problem.getEvaluations(),
                         problem.isFinalTargetHit() ? "hit" : "not hit");
            }
        });
        state.setCurrent(null);

        if (run[0] == firstRun) {
            log.warn("The COCO suite '{}' has no problems in dimension {} ({}): {} did not run.", suiteName, dimension, suiteOptions, configurationFile);
        }

        suite.finalizeSuite();
        return run[0];
    }

    private String valueOr(final String entry, final String defaultValue) {
        final Object value = board.getOrNull(entry);
        return value == null ? defaultValue : value.toString();
    }

    /**
     * @return the value in double quotes, as COCO's option strings need it for values with spaces.
     */
    private static String quoted(final String value) {
        return "\"" + value.replace("\"", "'") + "\"";
    }
}
