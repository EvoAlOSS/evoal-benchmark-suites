package de.evoal.benchmark.coco.experiment;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.benchmark.coco.binding.Problem;
import de.evoal.core.api.cdi.ScopeControl;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.run.RunParameters;
import de.evoal.optimisation.api.run.SearchRunner;

import de.evoal.benchmark.coco.main.CocoExperimentState;

/**
 * Runs the COCO experiment with COCO's C code and a runner that records the run of every problem,
 *   and checks the run numbers: they follow from the problem, so they do not change with the
 *   filters of the suite or the order of the configurations, and the repetitions of a function
 *   instance get their own run numbers and folders. The experiment gets its collaborators by
 *   reflection ({@link CocoExperimentHarness}). COCO writes into {@code exdata} of the working
 *   folder, which failsafe sets to a folder below {@code target}.
 */
public class CocoExperimentRunNumbersIT {
    /**
     * Runs the experiment and returns its runs.
     *
     * @param configurations the configuration files, e.g. {@code d2.ol,d3.ol}: the digits after
     *   the {@code d} are the dimension of the configuration
     * @param suiteInstance the suite instance
     * @param suiteOptions the suite options
     * @return the runs in their order
     * @throws Exception if the experiment fails
     */
    private static List<RecordedRun> runExperiment(final String configurations, final String suiteInstance,
                                                   final String suiteOptions) throws Exception {
        final String resultFolder = "run-numbers-test";
        final Path data = Path.of(CocoObservers.DATA_FOLDER, resultFolder);
        CocoExperimentHarness.deleteFolder(data);

        final Map<String, Object> entries = Map.of(
                CocoBlackboardEntries.CONFIGURATIONS, configurations,
                CocoBlackboardEntries.RESULT_FOLDER, resultFolder,
                CocoBlackboardEntries.SUITE_INSTANCE, suiteInstance,
                CocoBlackboardEntries.SUITE_OPTIONS, suiteOptions,
                OptimisationBlackboardEntries.EVALUATION_OUTPUT_FOLDER, "output");
        final CocoExperimentState state = new CocoExperimentState();
        final RecordingRunner runner = new RecordingRunner(state);
        final CocoExperiment experiment = CocoExperimentHarness.createExperiment(entries, state, runner,
                                                                                 runner::searchSpace);

        experiment.run();

        return runner.runs;
    }

    /**
     * @return the run number of every problem id of the runs without repetitions
     */
    private static Map<String, Long> runNumbersByProblem(final List<RecordedRun> runs) {
        final Map<String, Long> numbers = new HashMap<>();
        for(final RecordedRun run : runs) {
            final Long other = numbers.put(run.problemId(), run.number());
            Assertions.assertNull(other, "one run of " + run.problemId());
        }

        return numbers;
    }

    @Nested
    @DisplayName("given an experiment with other filters and another order of the configurations")
    class OtherFiltersAndOrder {
        @Test
        public void problemsKeepTheirRunNumbers() throws Exception {
            // given
            final List<RecordedRun> first = runExperiment("d2.ol,d3.ol", "instances: 1-3", "function_indices: 1-2");

            // when
            final List<RecordedRun> second = runExperiment("d3.ol,d2.ol", "instances: 2", "function_indices: 2");

            // then
            final Map<String, Long> firstNumbers = runNumbersByProblem(first);
            final Map<String, Long> secondNumbers = runNumbersByProblem(second);
            Assertions.assertEquals(12, firstNumbers.size());
            Assertions.assertEquals(2, secondNumbers.size());
            for(final Map.Entry<String, Long> problem : secondNumbers.entrySet()) {
                Assertions.assertEquals(firstNumbers.get(problem.getKey()), problem.getValue(), problem.getKey());
            }
            Assertions.assertEquals(3_002_002L, secondNumbers.get("bbob_f002_i02_d03"));
            Assertions.assertEquals(2_002_002L, secondNumbers.get("bbob_f002_i02_d02"));
        }
    }

    /**
     * A run that the runner recorded.
     *
     * @param problemId COCO's id of the problem
     * @param number the run number
     * @param outputFolder the output folder of the run
     */
    private record RecordedRun(String problemId, long number, File outputFolder) {
    }

    /**
     * A runner that records the run of every problem without evaluating it. The search space is
     *   the one of the configuration it set up last: the digits after the {@code d} of the file
     *   name are its dimension.
     */
    private static final class RecordingRunner extends SearchRunner {
        private static final Pattern DIMENSION = Pattern.compile("d(\\d+)\\D*\\.ol");

        private Space currentSearchSpace;

        private final List<RecordedRun> runs = new ArrayList<>();

        private final CocoExperimentState state;

        private RecordingRunner(final CocoExperimentState state) {
            this.state = state;
        }

        @Override
        public <X extends Throwable> void evaluate(final File outputFolder, final ScopeControl.Body<X> body) throws X {
            body.run();
        }

        @Override
        public void run(final OptimisationModule configuration, final RunParameters parameters) {
            final Problem problem = state.current()
                                         .orElseThrow();
            state.markProblemUsed();
            final String problemId = problem.getId();
            final RecordedRun run = new RecordedRun(problemId, parameters.number(), parameters.outputFolder());
            runs.add(run);
        }

        private Space searchSpace() {
            return currentSearchSpace;
        }

        @Override
        public OptimisationModule setUp(final String configurationFile) {
            final Matcher matcher = DIMENSION.matcher(configurationFile);
            if(!matcher.matches()) {
                throw new IllegalArgumentException("No dimension in " + configurationFile);
            }
            final String digits = matcher.group(1);
            final int dimension = Integer.parseInt(digits);
            currentSearchSpace = CocoExperimentHarness.searchSpace(dimension);

            return null;
        }
    }

    @Nested
    @DisplayName("given the suite instance of 2009, which runs every instance three times")
    class RepeatedInstances {
        @Test
        public void filteredPositionsGiveTheRepetitionsThatTheExperimentRuns() throws Exception {
            // when: the positions 6 to 15 are the second and the third run of the instances 1 to 5
            final List<RecordedRun> runs = runExperiment("d2.ol", "year: 2009",
                                                         "function_indices: 1 instance_indices: 6-15");

            // then: the repetitions count the runs that the experiment runs
            Assertions.assertEquals(10, runs.size());
            Assertions.assertEquals(2_001_001L, runs.get(0).number());
            Assertions.assertEquals(102_001_001L, runs.get(5).number());
        }

        @Test
        public void repetitionsGetTheirOwnRunNumbersAndFolders() throws Exception {
            // when
            final List<RecordedRun> runs = runExperiment("d2.ol", "year: 2009", "function_indices: 1");

            // then
            Assertions.assertEquals(15, runs.size());
            final long distinctNumbers = runs.stream()
                                             .map(RecordedRun::number)
                                             .distinct()
                                             .count();
            Assertions.assertEquals(15, distinctNumbers);

            final List<RecordedRun> firstInstance = runs.stream()
                                                        .filter(run -> run.problemId().equals("bbob_f001_i01_d02"))
                                                        .toList();
            Assertions.assertEquals(3, firstInstance.size());
            Assertions.assertEquals(List.of(2_001_001L, 102_001_001L, 202_001_001L),
                                    firstInstance.stream().map(RecordedRun::number).toList());
            Assertions.assertEquals(List.of("bbob_f001_i01_d02", "bbob_f001_i01_d02-repetition-1",
                                            "bbob_f001_i01_d02-repetition-2"),
                                    firstInstance.stream().map(run -> run.outputFolder().getName()).toList());
        }
    }

    @Nested
    @DisplayName("given two configurations of the same dimension")
    class TwoConfigurationsOfOneDimension {
        @Test
        public void experimentIsRejected() {
            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> runExperiment("d2.ol,d2b.ol", "instances: 1", "function_indices: 1"));

            // then
            Assertions.assertTrue(failure.getMessage().contains("have the same dimension 2"), failure.getMessage());
        }
    }
}
