package de.evoal.benchmark.coco.binding;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Checks that the binding reaches COCO's C code: the native library loads, the BBOB suite has
 *   its problems, and a problem evaluates and counts. The values themselves are COCO's.
 */
public class CocoBindingTest {
    @BeforeAll
    static void libraryOfThePlatformExists() {
        final String platform = CocoJNI.platform();
        Assumptions.assumeTrue(CocoBindingTest.class.getResource("/de/evoal/benchmark/coco/binding/lib/" + platform) != null,
                "no native library for " + platform);
    }

    @Test
    public void platformNamesFollowTheLibraryFolders() {
        final String platform = CocoJNI.platform();
        Assertions.assertTrue(platform.matches("[a-z0-9-]+-[a-z0-9_]+"), platform);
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
        } finally {
            suite.finalizeSuite();
        }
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
