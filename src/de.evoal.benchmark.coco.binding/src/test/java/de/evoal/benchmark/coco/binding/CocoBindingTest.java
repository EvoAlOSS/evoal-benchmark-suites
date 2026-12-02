package de.evoal.benchmark.coco.binding;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Checks that the binding reaches COCO's C code: the native library loads, the BBOB suite has
 *   its problems, and a problem evaluates and counts. The values themselves are COCO's.
 */
public class CocoBindingTest {
    @BeforeAll
    static void libraryOfThePlatformExists() throws Exception {
        NativeLibraryHelper.requireLibraryOfThePlatform();
    }

    @Test
    public void bbobSuiteHasItsProblems() throws Exception {
        final Suite suite = new Suite("bbob", "instances: 1-15", "");
        try {
            // 24 functions in the dimensions 2, 3, 5, 10, 20, 40 with 15 instances each
            Assertions.assertEquals(24 * 6 * 15, suite.getNumberOfProblems());
        } finally {
            suite.finalizeSuite();
        }
    }

    @Test
    public void problemEvaluatesAndCountsItsEvaluations() throws Exception {
        final Suite suite = new Suite("bbob", "instances: 1-15", "");
        try {
            final Problem problem = suite.getProblemByFuncDimInst(7, 5, 3);
            Assertions.assertNotNull(problem);
            try (problem) {
                Assertions.assertEquals("bbob_f007_i03_d05", problem.getId());
                Assertions.assertEquals(5, problem.getDimension());
                Assertions.assertEquals(1, problem.getNumberOfObjectives());
                Assertions.assertEquals(0, problem.getNumberOfConstraints());
                Assertions.assertArrayEquals(new double[] {-5, -5, -5, -5, -5}, problem.getSmallestValuesOfInterest());
                Assertions.assertArrayEquals(new double[] {5, 5, 5, 5, 5}, problem.getLargestValuesOfInterest());

                final double[] x = {1.0, -2.0, 0.5, 3.0, -4.0};
                final double first = problem.evaluateFunction(x)[0];
                final double second = problem.evaluateFunction(x.clone())[0];
                final double other = problem.evaluateFunction(new double[] {0, 0, 0, 0, 0})[0];

                Assertions.assertTrue(Double.isFinite(first));
                Assertions.assertEquals(first, second);
                Assertions.assertNotEquals(first, other);
                Assertions.assertEquals(3, problem.getEvaluations());
                Assertions.assertFalse(problem.isFinalTargetHit());
            }
        } finally {
            suite.finalizeSuite();
        }
    }

    @Test
    public void ownedProblemIsFreedAndRejectsCallsToCoco() throws Exception {
        try (Suite suite = new Suite("bbob", "instances: 1", "")) {
            final Problem problem = suite.getProblemByFuncDimInst(1, 2, 1);
            Assertions.assertTrue(problem.isOwnedByCaller());

            problem.close();
            problem.close();

            Assertions.assertTrue(problem.isClosed());
            Assertions.assertThrows(IllegalStateException.class, () -> problem.evaluateFunction(new double[] {0, 0}));
            Assertions.assertThrows(IllegalStateException.class, problem::getEvaluations);
            // the values read at creation stay
            Assertions.assertEquals("bbob_f001_i01_d02", problem.getId());
            Assertions.assertEquals(2, problem.getDimension());
        }
    }

    @Test
    public void closedSuiteRejectsCallsToCoco() throws Exception {
        final Suite suite = new Suite("bbob", "instances: 1", "");
        suite.close();
        suite.close();

        Assertions.assertTrue(suite.isClosed());
        Assertions.assertThrows(IllegalStateException.class, suite::getNumberOfProblems);
        Assertions.assertThrows(IllegalStateException.class, () -> suite.getProblemByFuncDimInst(1, 2, 1));
    }

    @Test
    public void suiteOwnedProblemIsClosedByTheNextProblem() throws Exception {
        try (Observer observer = new Observer("no_observer", "");
             Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1-2")) {
            final Benchmark benchmark = new Benchmark(suite, observer);

            final Problem first = benchmark.getNextProblem();
            Assertions.assertFalse(first.isOwnedByCaller());
            Assertions.assertFalse(first.isClosed());
            Assertions.assertTrue(Double.isFinite(first.evaluateFunction(new double[] {0, 0})[0]));

            final Problem second = benchmark.getNextProblem();
            Assertions.assertTrue(first.isClosed(), "COCO freed the first problem when it fetched the second");
            Assertions.assertThrows(IllegalStateException.class, () -> first.evaluateFunction(new double[] {0, 0}));
            Assertions.assertFalse(second.isClosed());

            // closing a problem of the suite does not free it, the suite does
            second.close();
            Assertions.assertTrue(second.isClosed());
        }
    }

    @Test
    public void lastProblemStaysOpenUntilTheSuiteIsClosed() throws Exception {
        try (Observer observer = new Observer("no_observer", "")) {
            final Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1");
            final Benchmark benchmark = new Benchmark(suite, observer);

            final Problem last = benchmark.getNextProblem();
            Assertions.assertNull(benchmark.getNextProblem());
            Assertions.assertFalse(last.isClosed(), "COCO keeps the current problem at the end of the suite");
            Assertions.assertTrue(Double.isFinite(last.evaluateFunction(new double[] {0, 0})[0]));

            suite.close();
            Assertions.assertTrue(last.isClosed(), "closing the suite freed its current problem");
        }
    }

    @Test
    public void observerIsNotClosedWhileItsSuiteIsOpen() throws Exception {
        final Observer observer = new Observer("no_observer", "");
        final Suite suite = new Suite("bbob", "instances: 1", "dimensions: 2 function_indices: 1");
        new Benchmark(suite, observer);

        Assertions.assertThrows(IllegalStateException.class, observer::close);
        Assertions.assertFalse(observer.isClosed());

        suite.close();
        observer.close();
        Assertions.assertTrue(observer.isClosed());
    }

    @Test
    public void unknownProblemIsNull() throws Exception {
        final Suite suite = new Suite("bbob", "instances: 1-15", "");
        try {
            // BBOB has no dimension 4
            Assertions.assertNull(suite.getProblemByFuncDimInst(1, 4, 1));
        } finally {
            suite.finalizeSuite();
        }
    }
}
