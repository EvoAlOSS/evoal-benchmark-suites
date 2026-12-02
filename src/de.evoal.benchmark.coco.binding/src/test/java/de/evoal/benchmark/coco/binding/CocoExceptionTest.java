package de.evoal.benchmark.coco.binding;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Checks that COCO's errors ({@code coco_error}) throw a {@link CocoException} instead of ending
 *   the JVM, and that the objects stay usable and close afterwards. COCO writes the data of its
 *   observers into {@code exdata} of the working folder, which surefire sets to a folder below
 *   {@code target}. The tests close suite and observer also when they fail, so no bbob logger stays
 *   open in the JVM (COCO allows one at a time).
 */
public class CocoExceptionTest {
    private static final String OPEN_LOGGER_MESSAGE = "The current bbob_logger (observer) must be closed before a new"
            + " one is opened";

    @BeforeAll
    static void libraryOfThePlatformExists() throws Exception {
        NativeLibraryHelper.requireLibraryOfThePlatform();
    }

    /**
     * Replaces the folder and its content by an empty file of the same name, so that COCO can create
     *   nothing in it, also as root.
     *
     * @param folder the folder
     * @throws IOException if replacing fails
     */
    private static void replaceByFile(final Path folder) throws IOException {
        final List<Path> paths;
        try(Stream<Path> walk = Files.walk(folder)) {
            paths = walk.sorted(Comparator.reverseOrder())
                        .toList();
        }
        for(final Path path : paths) {
            Files.delete(path);
        }
        Files.createFile(folder);
    }

    /**
     * @return a result folder name that no test used before
     */
    private static String uniqueResultFolder() {
        return "coco-error-test-" + UUID.randomUUID();
    }

    @Nested
    @DisplayName("given a bbob observer whose result folder is replaced by a file")
    class BbobObserverWithoutFolder {
        @Test
        public void firstEvaluationThrowsAndSuiteAndObserverClose() throws Exception {
            // given
            final String resultFolder = uniqueResultFolder();
            final Observer observer = new Observer("bbob", "result_folder: " + resultFolder);
            final Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1");
            try {
                final Benchmark benchmark = new Benchmark(suite, observer);
                final Problem problem = benchmark.getNextProblem();
                final Path folder = Path.of("exdata", resultFolder);
                replaceByFile(folder);

                final double[] origin = {0, 0};

                // when: the bbob logger creates its folders and files in the first evaluation
                final CocoException exception = Assertions.assertThrows(CocoException.class,
                                                                        () -> problem.evaluateFunction(origin));

                // then
                Assertions.assertTrue(exception.getMessage().startsWith("coco_mkdir(): unable to create"),
                                      exception.getMessage());
            } finally {
                suite.close();
                observer.close();
            }

            // then
            Assertions.assertTrue(suite.isClosed());
            Assertions.assertTrue(observer.isClosed());
        }

        @Test
        public void newBbobObserverWorksAfterTheError() throws Exception {
            // given: an error in the first evaluation, as above
            final String brokenFolder = uniqueResultFolder();
            try(Observer observer = new Observer("bbob", "result_folder: " + brokenFolder);
                Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1")) {
                final Problem problem = new Benchmark(suite, observer).getNextProblem();
                final Path folder = Path.of("exdata", brokenFolder);
                replaceByFile(folder);
                Assertions.assertThrows(CocoException.class, () -> problem.evaluateFunction(new double[] {0, 0}));
            }

            // when: COCO allows one bbob logger at a time, so the first one is closed
            try(Observer observer = new Observer("bbob", "result_folder: " + uniqueResultFolder());
                Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1")) {
                final Problem problem = new Benchmark(suite, observer).getNextProblem();

                // then
                Assertions.assertTrue(Double.isFinite(problem.evaluateFunction(new double[] {0, 0})[0]));
            }
        }
    }

    @Nested
    @DisplayName("given a bbob-biobj observer whose result folder is replaced by a file after the first problem")
    class BiobjObserverWithoutFolder {
        @Test
        public void nextProblemThrowsAndClosesTheFirstProblem() throws Exception {
            // given
            final String resultFolder = uniqueResultFolder();
            final Observer observer = new Observer("bbob-biobj", "result_folder: " + resultFolder);
            final Suite suite = new Suite("bbob-biobj", "instances: 1-2", "dimensions: 2 function_indices: 1");
            final Problem first;
            try {
                final Benchmark benchmark = new Benchmark(suite, observer);
                first = benchmark.getNextProblem();
                Assertions.assertEquals(2, first.evaluateFunction(new double[] {0, 0}).length);
                final Path folder = Path.of("exdata", resultFolder);
                replaceByFile(folder);

                // when: COCO frees the first problem, then the logger of the second cannot create its files
                final Exception exception = Assertions.assertThrows(Exception.class, benchmark::getNextProblem);

                // then
                Assertions.assertInstanceOf(CocoException.class, exception.getCause());
                Assertions.assertTrue(first.isClosed(), "COCO freed the first problem before the error");
            } finally {
                // closing the suite must not free the first problem again
                suite.close();
                observer.close();
            }

            // then
            Assertions.assertTrue(suite.isClosed());
            Assertions.assertTrue(observer.isClosed());
        }
    }

    @Nested
    @DisplayName("given an open bbob logger and a second bbob observer")
    class SecondBbobObserver {
        private Observer firstObserver;

        private Suite firstSuite;

        private Benchmark second;

        private Observer secondObserver;

        private Suite secondSuite;

        @AfterEach
        void closeSuitesAndObservers() {
            // null if creating it failed
            for(final AutoCloseable closeable : new AutoCloseable[] {firstSuite, secondSuite, firstObserver,
                                                                     secondObserver}) {
                if(closeable != null) {
                    Assertions.assertDoesNotThrow(closeable::close);
                }
            }
        }

        @Test
        public void errorOnAnotherThreadIsThrownThere() throws Exception {
            // given
            final ExecutorService executor = Executors.newSingleThreadExecutor();
            try {
                // when
                final Future<Problem> problem = executor.submit(second::getNextProblem);

                // then
                final ExecutionException exception = Assertions.assertThrows(ExecutionException.class, problem::get);
                Assertions.assertInstanceOf(CocoException.class, exception.getCause().getCause());
                Assertions.assertEquals(OPEN_LOGGER_MESSAGE, exception.getCause().getCause().getMessage());
            } finally {
                executor.shutdownNow();
            }

            // when: on the test thread, after the first logger is closed
            firstSuite.close();
            final Problem problem = second.getNextProblem();

            // then
            Assertions.assertTrue(Double.isFinite(problem.evaluateFunction(new double[] {0, 0})[0]));
        }

        @Test
        public void nextProblemThrowsAndTheSuiteStaysUsable() throws Exception {
            // when: COCO allows one bbob logger at a time
            final Exception first = Assertions.assertThrows(Exception.class, second::getNextProblem);
            final Exception again = Assertions.assertThrows(Exception.class, second::getNextProblem);

            // then
            Assertions.assertInstanceOf(CocoException.class, first.getCause());
            Assertions.assertEquals(OPEN_LOGGER_MESSAGE, first.getCause().getMessage());
            Assertions.assertInstanceOf(CocoException.class, again.getCause());

            // when: the first logger is closed, the suite goes on with its third problem
            firstSuite.close();
            final Problem problem = second.getNextProblem();

            // then
            Assertions.assertEquals("bbob_f003_i01_d02", problem.getId());
            Assertions.assertTrue(Double.isFinite(problem.evaluateFunction(new double[] {0, 0})[0]));
        }

        @BeforeEach
        void openBbobLogger() throws Exception {
            firstObserver = new Observer("bbob", "result_folder: " + uniqueResultFolder());
            firstSuite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1");
            new Benchmark(firstSuite, firstObserver).getNextProblem();

            secondObserver = new Observer("bbob", "result_folder: " + uniqueResultFolder());
            secondSuite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1-3");
            second = new Benchmark(secondSuite, secondObserver);
        }
    }

    @Nested
    @DisplayName("given an unknown suite name")
    class UnknownSuite {
        @Test
        public void suiteConstructorThrowsCocosError() {
            // when
            final Exception exception = Assertions.assertThrows(Exception.class, () -> new Suite("unknown", "", ""));

            // then
            Assertions.assertInstanceOf(CocoException.class, exception.getCause());
            Assertions.assertEquals("coco_suite_intialize(): unknown problem suite", exception.getCause().getMessage());
        }
    }
}
