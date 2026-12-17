package de.evoal.benchmark.coco.binding;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Checks that the binding reaches COCO's C code: the native library loads, the BBOB suite has
 *   its problems, a problem evaluates and counts, and an observer logs a restart. The values
 *   themselves are COCO's. COCO writes the data of the bbob observer into {@code exdata} of the
 *   working folder, which surefire sets to a folder below {@code target}.
 */
public class CocoBindingTest {
    @BeforeAll
    static void libraryOfThePlatformExists() throws Exception {
        NativeLibraryHelper.requireLibraryOfThePlatform();
    }

    @Nested
    @DisplayName("given the bbob suite with the instances 1 to 15")
    class SuiteWithFifteenInstances {
        private Suite suite;

        @Test
        public void bbobSuiteHasItsProblems() throws Exception {
            // when
            final long numberOfProblems = suite.getNumberOfProblems();

            // then: 24 functions in the dimensions 2, 3, 5, 10, 20, 40 with 15 instances each
            Assertions.assertEquals(24 * 6 * 15, numberOfProblems);
        }

        @AfterEach
        void closeSuite() throws Exception {
            // null if creating it failed
            if(suite != null) {
                suite.finalizeSuite();
            }
        }

        @BeforeEach
        void createSuite() throws Exception {
            suite = new Suite("bbob", "instances: 1-15", "");
        }

        @Test
        public void problemEvaluatesAndCountsItsEvaluations() throws Exception {
            // given
            final Problem problem = suite.getProblemByFuncDimInst(7, 5, 3);
            Assertions.assertNotNull(problem);
            try(problem) {
                final double[] x = {1.0, -2.0, 0.5, 3.0, -4.0};
                final double[] copy = x.clone();
                final double[] origin = {0, 0, 0, 0, 0};

                // when
                final double first = problem.evaluateFunction(x)[0];
                final double second = problem.evaluateFunction(copy)[0];
                final double other = problem.evaluateFunction(origin)[0];

                // then
                Assertions.assertEquals("bbob_f007_i03_d05", problem.getId());
                Assertions.assertEquals(5, problem.getDimension());
                Assertions.assertEquals(1, problem.getNumberOfObjectives());
                Assertions.assertEquals(0, problem.getNumberOfConstraints());
                Assertions.assertArrayEquals(new double[] {-5, -5, -5, -5, -5}, problem.getSmallestValuesOfInterest());
                Assertions.assertArrayEquals(new double[] {5, 5, 5, 5, 5}, problem.getLargestValuesOfInterest());
                Assertions.assertTrue(Double.isFinite(first));
                Assertions.assertEquals(first, second);
                Assertions.assertNotEquals(first, other);
                Assertions.assertEquals(3, problem.getEvaluations());
                Assertions.assertFalse(problem.isFinalTargetHit());
            }
        }

        @Test
        public void unknownProblemIsNull() throws Exception {
            // when: BBOB has no dimension 4
            final Problem problem = suite.getProblemByFuncDimInst(1, 4, 1);

            // then
            Assertions.assertNull(problem);
        }
    }

    @Nested
    @DisplayName("given a problem that belongs to the caller")
    class ProblemOfTheCaller {
        @Test
        public void ownedProblemIsFreedAndRejectsCallsToCoco() throws Exception {
            try(Suite suite = new Suite("bbob", "instances: 1", "")) {
                // given
                final Problem problem = suite.getProblemByFuncDimInst(1, 2, 1);
                Assertions.assertTrue(problem.isOwnedByCaller());

                // when
                problem.close();
                problem.close();

                // then
                Assertions.assertTrue(problem.isClosed());
                Assertions.assertThrows(IllegalStateException.class,
                                        () -> problem.evaluateFunction(new double[] {0, 0}));
                Assertions.assertThrows(IllegalStateException.class, problem::getEvaluations);
                // the values read at creation stay
                Assertions.assertEquals("bbob_f001_i01_d02", problem.getId());
                Assertions.assertEquals(2, problem.getDimension());
            }
        }
    }

    @Nested
    @DisplayName("given a suite")
    class OneSuite {
        @Test
        public void closedSuiteRejectsCallsToCoco() throws Exception {
            // given
            final Suite suite = new Suite("bbob", "instances: 1", "");

            // when
            suite.close();
            suite.close();

            // then
            Assertions.assertTrue(suite.isClosed());
            Assertions.assertThrows(IllegalStateException.class, suite::getNumberOfProblems);
            Assertions.assertThrows(IllegalStateException.class, () -> suite.getProblemByFuncDimInst(1, 2, 1));
        }
    }

    @Nested
    @DisplayName("given a benchmark of a suite and an observer")
    class BenchmarkOfASuite {
        @Test
        public void lastProblemStaysOpenUntilTheSuiteIsClosed() throws Exception {
            try(Observer observer = new Observer("no_observer", "")) {
                // given
                final Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1");
                final Benchmark benchmark = new Benchmark(suite, observer);
                final Problem last = benchmark.getNextProblem();

                // when
                final Problem afterTheLast = benchmark.getNextProblem();

                // then
                Assertions.assertNull(afterTheLast);
                Assertions.assertFalse(last.isClosed(), "COCO keeps the current problem at the end of the suite");
                Assertions.assertTrue(Double.isFinite(last.evaluateFunction(new double[] {0, 0})[0]));

                // when
                suite.close();

                // then
                Assertions.assertTrue(last.isClosed(), "closing the suite freed its current problem");
            }
        }

        @Test
        public void observerIsNotClosedWhileItsSuiteIsOpen() throws Exception {
            // given
            final Observer observer = new Observer("no_observer", "");
            final Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1");
            new Benchmark(suite, observer);

            // when / then
            Assertions.assertThrows(IllegalStateException.class, observer::close);
            Assertions.assertFalse(observer.isClosed());

            // when
            suite.close();
            observer.close();

            // then
            Assertions.assertTrue(observer.isClosed());
        }

        @Test
        public void suiteOwnedProblemIsClosedByTheNextProblem() throws Exception {
            try(Observer observer = new Observer("no_observer", "");
                Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1-2")) {
                // given
                final Benchmark benchmark = new Benchmark(suite, observer);
                final Problem first = benchmark.getNextProblem();
                Assertions.assertFalse(first.isOwnedByCaller());
                Assertions.assertFalse(first.isClosed());
                Assertions.assertTrue(Double.isFinite(first.evaluateFunction(new double[] {0, 0})[0]));

                // when
                final Problem second = benchmark.getNextProblem();

                // then
                Assertions.assertTrue(first.isClosed(), "COCO freed the first problem when it fetched the second");
                Assertions.assertThrows(IllegalStateException.class,
                                        () -> first.evaluateFunction(new double[] {0, 0}));
                Assertions.assertFalse(second.isClosed());

                // when: closing a problem of the suite does not free it, the suite does
                second.close();

                // then
                Assertions.assertTrue(second.isClosed());
            }
        }
    }

    @Nested
    @DisplayName("given a bbob observer and an evaluated problem of its benchmark")
    class RestartWithABbobObserver {
        /**
         * @return the lines of the files with the extension in the folder and its subfolders
         */
        private static List<String> linesOfFiles(final Path folder, final String extension) throws IOException {
            try(Stream<Path> walk = Files.walk(folder)) {
                final List<Path> files = walk.filter(path -> path.toString().endsWith(extension))
                                             .toList();
                Assertions.assertEquals(1, files.size(), files.toString());

                return Files.readAllLines(files.getFirst());
            }
        }

        @Test
        public void evaluationAfterTheRestartIsLogged() throws Exception {
            // given
            final String resultFolder = "coco-restart-test-" + UUID.randomUUID();
            try(Observer observer = new Observer("bbob", "result_folder: " + resultFolder);
                Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1")) {
                final Problem problem = new Benchmark(suite, observer).getNextProblem();
                problem.evaluateFunction(new double[] {0, 0});

                // when
                observer.signalRestart(problem);
                problem.evaluateFunction(new double[] {1, 1});
            }

            // then: the restart file has a line for the evaluation after the restart
            final List<String> lines = linesOfFiles(Path.of("exdata", resultFolder), ".rdat");
            final long dataLines = lines.stream()
                                        .filter(line -> !line.startsWith("%"))
                                        .count();
            Assertions.assertEquals(1, dataLines, lines.toString());
        }
    }

    @Nested
    @DisplayName("given a closed observer and a problem of its benchmark")
    class RestartWithAClosedObserver {
        @Test
        public void restartIsRejected() throws Exception {
            // given
            final Observer observer = new Observer("no_observer", "");
            final Problem problem;
            try(Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1")) {
                problem = new Benchmark(suite, observer).getNextProblem();
            }
            observer.close();

            // when / then
            Assertions.assertThrows(IllegalStateException.class, () -> observer.signalRestart(problem));
        }
    }

    @Nested
    @DisplayName("given an observer and a problem of its benchmark that the next problem closed")
    class RestartOfAClosedProblem {
        @Test
        public void restartIsRejected() throws Exception {
            try(Observer observer = new Observer("no_observer", "");
                Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1-2")) {
                // given: fetching the next problem frees the first
                final Benchmark benchmark = new Benchmark(suite, observer);
                final Problem first = benchmark.getNextProblem();
                benchmark.getNextProblem();

                // when / then
                Assertions.assertThrows(IllegalArgumentException.class, () -> observer.signalRestart(first));
            }
        }
    }

    @Nested
    @DisplayName("given an observer and a problem of a benchmark with another observer")
    class RestartOfAProblemOfAnotherObserver {
        @Test
        public void restartIsRejected() throws Exception {
            try(Observer observer = new Observer("no_observer", "");
                Observer other = new Observer("no_observer", "");
                Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1")) {
                // given
                final Problem problem = new Benchmark(suite, other).getNextProblem();

                // when / then
                Assertions.assertThrows(IllegalArgumentException.class, () -> observer.signalRestart(problem));
            }
        }
    }

    @Nested
    @DisplayName("given an observer and a problem of Suite.getProblemByFuncDimInst")
    class RestartOfAProblemOfTheCaller {
        @Test
        public void restartIsRejected() throws Exception {
            try(Observer observer = new Observer("no_observer", "");
                Suite suite = new Suite("bbob", "instances: 1", "")) {
                // given: a problem without an observer
                final Problem problem = suite.getProblemByFuncDimInst(1, 2, 1);
                try(problem) {
                    // when / then
                    Assertions.assertThrows(IllegalArgumentException.class, () -> observer.signalRestart(problem));
                }
            }
        }
    }

    @Nested
    @DisplayName("given the observer no_observer and an evaluated problem of its benchmark")
    class RestartWithoutAnObserver {
        @Test
        public void restartIsIgnored() throws Exception {
            try(Observer observer = new Observer("no_observer", "");
                Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1")) {
                // given
                final Problem problem = new Benchmark(suite, observer).getNextProblem();
                problem.evaluateFunction(new double[] {0, 0});

                // when: COCO only warns
                observer.signalRestart(problem);

                // then
                Assertions.assertTrue(Double.isFinite(problem.evaluateFunction(new double[] {1, 1})[0]));
            }
        }
    }
}
