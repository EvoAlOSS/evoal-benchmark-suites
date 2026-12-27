package de.evoal.benchmark.coco.experiment;

import java.io.File;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.inject.Provider;

import lombok.extern.slf4j.Slf4j;

import de.evoal.benchmark.coco.binding.Benchmark;
import de.evoal.benchmark.coco.binding.CocoJNI;
import de.evoal.benchmark.coco.binding.Observer;
import de.evoal.benchmark.coco.binding.Problem;
import de.evoal.benchmark.coco.binding.Suite;
import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.Application;
import de.evoal.core.api.cdi.MainClass;
import de.evoal.core.api.languages.Overrides;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.run.RunParameters;
import de.evoal.optimisation.api.run.SearchRunner;

import de.evoal.benchmark.coco.main.CocoExperimentState;
import de.evoal.benchmark.coco.main.CocoSuites;

/**
 * The COCO experiment: runs one algorithm configuration per dimension for every problem of a COCO
 *   suite in that dimension, in one process with one COCO observer, so that COCO's post-processing
 *   (cocopp) gets the data of the whole experiment in one folder ({@code exdata/<result folder>}).
 * <p>
 * The configurations are for the problems of the dimensions
 *   ({@code de.evoal.benchmark.coco.bbob.d<D>.'bbob-d<D>'}), which evaluate the problem the
 *   experiment currently runs ('coco-experiment-problem'). Every problem gets one run with its own
 *   run number, which follows from the problem ({@link CocoRunNumbers}), so its random numbers do
 *   not depend on the other problems, the filters of the suite or the order of the
 *   configurations. A suite instance that repeats an instance number (e.g. {@code year: 2009})
 *   runs the problem once per repetition, each with its own run number and folder. Every
 *   configuration has a dimension of its own. The budget is the configuration's (COCO's convention: a
 *   multiple of the dimension, 'evaluation-budget'). The outputs of EvoAl's statistics writers go to
 *   {@code <output folder>/<configuration>/<problem id>}.
 * <p>
 * The configurations get no overrides of {@code core:override}: the experiment stops if the command
 *   line gives some ({@link Overrides#rejectIfGiven}).
 */
@Application(
        name = CocoExperiment.NAME,
        documentation = """
Runs a COCO experiment: one algorithm configuration per dimension for every problem
of a COCO suite (default: bbob) in that dimension, with COCO's observer, whose data
(exdata/<coco:result-folder>) cocopp reads. The configurations are passed as
coco:configurations (comma-separated OL files).
""")
@ApplicationScoped
@Slf4j
public class CocoExperiment implements MainClass {
    /**
     * The name of the application, the value of {@code -Bcore:main}.
     */
    public static final String NAME = "coco-experiment";

    private static final String OL_EXTENSION = ".ol";

    @Inject
    private Blackboard board;

    @Inject
    private SearchRunner runner;

    @Inject @Named("search-space")
    private Provider<Space> searchSpace;

    @Inject
    private CocoExperimentState state;

    /**
     * Sets up every configuration and checks that BBOB has the dimension of its problem and that
     *   no other configuration has it, so a wrong configuration fails before the first run. Two
     *   configurations of one dimension would run its problems with the same run numbers, so with
     *   the same random numbers, and COCO would count them as separate runs.
     */
    private void checkDimensions(final List<String> configurations) {
        final Map<Integer, String> configurationsByDimension = new HashMap<>();
        for(final String configurationFile : configurations) {
            runner.setUp(configurationFile);
            final int dimension = searchSpace.get().size();
            CocoSuites.checkDimension(dimension, "the number of search features of " + configurationFile);

            final String otherFile = configurationsByDimension.putIfAbsent(dimension, configurationFile);
            if(otherFile != null) {
                throw new IllegalArgumentException("The configurations " + otherFile + " and " + configurationFile
                        + " (" + CocoBlackboardEntries.CONFIGURATIONS + ") have the same dimension " + dimension
                        + ". The experiment takes one configuration per dimension: both would run its problems with "
                        + "the same run numbers.");
            }
        }
    }

    /**
     * @return the output folder of every configuration: the folder in the output folder whose
     *   name is the file name of the configuration without {@code .ol}
     * @throws IllegalArgumentException if two configurations have the same folder
     */
    static Map<String, File> configurationFolders(final List<String> configurations, final File outputFolder) {
        final Map<String, String> filesByFolder = new HashMap<>();
        final Map<String, File> folders = new LinkedHashMap<>();
        for(final String configurationFile : configurations) {
            final String folderName = folderName(configurationFile);
            final String otherFile = filesByFolder.putIfAbsent(folderName, configurationFile);
            if(otherFile != null) {
                throw new IllegalArgumentException("The configurations " + otherFile + " and " + configurationFile
                        + " (" + CocoBlackboardEntries.CONFIGURATIONS + ") have the same output folder '" + folderName
                        + "'.");
            }

            folders.put(configurationFile, new File(outputFolder, folderName));
        }
        return folders;
    }

    /**
     * @return the file name of the configuration without {@code .ol}
     */
    static String folderName(final String configurationFile) {
        final String fileName = new File(configurationFile).getName();
        final boolean isOlFile = fileName.endsWith(OL_EXTENSION) && fileName.length() > OL_EXTENSION.length();
        if(!isOlFile) {
            return fileName;
        }
        final int lengthWithoutExtension = fileName.length() - OL_EXTENSION.length();

        return fileName.substring(0, lengthWithoutExtension);
    }

    /**
     * @return the folder of a run of the problem in the folder of the configuration: the problem
     *   id, and for a repetition of its function instance {@code <problem id>-repetition-<k>}
     */
    static File problemFolder(final File configurationFolder, final String problemId, final int repetition) {
        final String folderName = repetition == 0 ? problemId : problemId + "-repetition-" + repetition;

        return new File(configurationFolder, folderName);
    }

    /**
     * @return the value in double quotes, as COCO's option strings need it for values with spaces.
     *   {@link CocoObservers#checkOptions(String, String, String)} rejects values with double quotes.
     */
    private static String quoted(final String value) {
        return "\"" + value + "\"";
    }

    /**
     * Runs the experiment.
     *
     * @throws de.evoal.core.api.utils.EvoAlShutDownException with exit code 3 if the command line
     *   gives overrides, which the configurations do not get, before anything is read or written
     */
    @Override
    public void run() {
        Overrides.rejectIfGiven(board, NAME);

        final String configurationList = board.get(CocoBlackboardEntries.CONFIGURATIONS);
        final String[] configurationFiles = configurationList.split(",");
        final List<String> configurations = Arrays.stream(configurationFiles)
                                                  .map(String::trim)
                                                  .filter(file -> !file.isEmpty())
                                                  .toList();
        final String suiteName = valueOr(CocoBlackboardEntries.SUITE, CocoSuites.SUITE);
        final String suiteInstance = valueOr(CocoBlackboardEntries.SUITE_INSTANCE, "");
        final String suiteOptions = valueOr(CocoBlackboardEntries.SUITE_OPTIONS, "");
        final Object outputFolderEntry = board.get(OptimisationBlackboardEntries.EVALUATION_OUTPUT_FOLDER);
        final String outputFolderName = outputFolderEntry.toString();
        final File outputFolder = new File(outputFolderName);
        final String resultFolder = valueOr(CocoBlackboardEntries.RESULT_FOLDER, "evoal");
        final String algorithmName = valueOr(CocoBlackboardEntries.ALGORITHM_NAME, "EvoAl");
        final String algorithmInfo = valueOr(CocoBlackboardEntries.ALGORITHM_INFO, "");

        // COCO fails on invalid inputs with its own messages or overflows its buffers, so they are checked before
        // COCO gets them
        CocoSuites.checkSuite(CocoBlackboardEntries.SUITE, suiteName);
        CocoSuites.checkSuiteInstance(CocoBlackboardEntries.SUITE_INSTANCE, suiteInstance);
        CocoSuites.checkSuiteOptions(CocoBlackboardEntries.SUITE_OPTIONS, suiteOptions);
        CocoObservers.checkOptions(resultFolder, algorithmName, algorithmInfo);
        final Path dataFolder = Path.of(CocoObservers.DATA_FOLDER);
        CocoObservers.checkDataFolder(dataFolder, resultFolder);
        final Map<String, File> configurationFolders = configurationFolders(configurations, outputFolder);
        checkDimensions(configurations);

        final String observerOptions = "result_folder: " + resultFolder
                + " algorithm_name: " + quoted(algorithmName)
                + " algorithm_info: " + quoted(algorithmInfo);

        try {
            CocoJNI.evoalSetLogLevel("warning");
            final Observer observer = new Observer(suiteName, observerOptions);

            runThenFinalise(() -> {
                for(final String configurationFile : configurations) {
                    final File configurationFolder = configurationFolders.get(configurationFile);
                    runConfiguration(configurationFile, configurationFolder, suiteName, suiteInstance, suiteOptions,
                                     observer);
                }
            }, observer::finalizeObserver);
        } catch(final Exception e) {
            throw new IllegalStateException("The COCO experiment failed.", e);
        } finally {
            state.setCurrent(null);
        }
    }

    /**
     * Runs the configuration for every problem of the suite in its dimension. The runs of a
     *   configuration form one evaluation whose output folder is the folder of the
     *   configuration, and every run writes into the folder of its problem
     *   ({@link #problemFolder(File, String, int)}). The run number follows from the problem and
     *   the repetition of its function instance ({@link CocoRunNumbers}). The suite is finalised
     *   also if a run fails, so COCO writes the data of the problem that ran.
     */
    private void runConfiguration(final String configurationFile,
                                  final File configurationFolder,
                                  final String suiteName,
                                  final String suiteInstance,
                                  final String suiteOptions,
                                  final Observer observer) throws Exception {
        final OptimisationModule configuration = runner.setUp(configurationFile);
        final int dimension = searchSpace.get().size();

        log.info("Running {} for the problems of the COCO suite '{}' in dimension {}.", configurationFile, suiteName,
                 dimension);

        // COCO reads the value of a key up to the next letter, so the dimension comes last
        final String options = (suiteOptions.trim() + " dimensions: " + dimension).trim();
        final Suite suite = new Suite(suiteName, suiteInstance, options);

        final long[] numberOfRuns = { 0 };
        // the runs of a problem so far, for the repetitions of a function instance (e.g. year: 2009)
        final Map<String, Integer> runsOfProblems = new HashMap<>();
        // everything after the suite's creation runs guarded, so the suite is closed before the observer
        runThenFinalise(() -> {
            final Benchmark benchmark = new Benchmark(suite, observer);
            state.startConfiguration();
            runner.evaluate(configurationFolder, () -> {
                Problem problem = benchmark.getNextProblem();
                while(problem != null) {
                    final String problemId = problem.getId();
                    final int problemDimension = problem.getDimension();
                    final int repetition = runsOfProblems.merge(problemId, 1, Integer::sum) - 1;
                    final long runNumber = CocoRunNumbers.runNumber(problemId, problemDimension, repetition);
                    final String problemName = problem.getName();
                    log.info("Running problem {} ({}), repetition {}, run {}.", problemId, problemName, repetition,
                             runNumber);

                    state.setCurrent(problem);
                    final File problemFolder = problemFolder(configurationFolder, problemId, repetition);
                    final RunParameters parameters = RunParameters.single(runNumber, problemFolder);
                    numberOfRuns[0]++;
                    runner.run(configuration, parameters);

                    log.info("Problem {}: {} evaluations, final target {}.", problemId, problem.getEvaluations(),
                             problem.isFinalTargetHit() ? "hit" : "not hit");

                    problem = benchmark.getNextProblem();
                }
                state.setCurrent(null);
            });
        }, suite::finalizeSuite);

        if(numberOfRuns[0] == 0) {
            log.warn("The COCO suite '{}' has no problems in dimension {} ({}): {} did not run.", suiteName, dimension,
                     suiteOptions, configurationFile);
        } else if(!state.isProblemUsed()) {
            log.warn("{} does not evaluate 'coco-experiment-problem', so COCO recorded no evaluations for its {} "
                     + "problems.", configurationFile, numberOfRuns[0]);
        }
    }

    /**
     * Runs the body and then the finaliser, also if the body fails. If both fail, the failure of
     *   the finaliser is added to the failure of the body as suppressed.
     */
    private static void runThenFinalise(final Step body, final Step finaliser) throws Exception {
        try {
            body.run();
        } catch(final Throwable failure) {
            try {
                finaliser.run();
            } catch(final Exception finalisationFailure) {
                failure.addSuppressed(finalisationFailure);
            }
            throw failure;
        }
        finaliser.run();
    }

    /**
     * @return the value of the blackboard entry as text, or the default value if it is not set
     */
    private String valueOr(final String entry, final String defaultValue) {
        final Object value = board.getOrNull(entry);
        return value == null ? defaultValue : value.toString();
    }

    /**
     * A step of the experiment that calls COCO.
     */
    @FunctionalInterface
    private interface Step {
        void run() throws Exception;
    }
}
