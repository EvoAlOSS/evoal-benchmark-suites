package de.evoal.benchmark.coco.main;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Checks that the inputs on which COCO's C code fails are rejected before COCO gets them, and
 *   that the valid inputs pass.
 */
public class CocoSuitesTest {
    private static final String PARAMETER = "coco:test";

    private static final String SOURCE = "4 search features";

    /**
     * Checks that the call fails with an {@link IllegalArgumentException} whose message contains
     *   the text.
     */
    private static void assertRejected(final String text, final Executable call) {
        final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class, call);
        final String message = failure.getMessage();
        final boolean containsText = message.contains(text);
        Assertions.assertTrue(containsText, message);
    }

    /**
     * @return {@code <key>: 1001,1002,...}, a value of more than 999 characters with fewer than
     *   1000 numbers.
     */
    private static String longNumbers(final String key) {
        final StringBuilder numbers = new StringBuilder(key + ": 1001");
        for(int number = 1002; number < 1500; number++) {
            numbers.append(',')
                   .append(number);
        }

        return numbers.toString();
    }

    @Nested
    @DisplayName("given a dimension")
    class Dimension {
        @ParameterizedTest
        @ValueSource(ints = {2, 3, 5, 10, 20, 40})
        public void bbobDimensionIsAccepted(final int dimension) {
            // when / then
            Assertions.assertDoesNotThrow(() -> CocoSuites.checkDimension(dimension, "test"));
        }

        @ParameterizedTest
        @ValueSource(ints = {1, 4, 41})
        public void otherDimensionIsRejected(final int dimension) {
            // when / then
            assertRejected("no dimension " + dimension, () -> CocoSuites.checkDimension(dimension, SOURCE));
            assertRejected(SOURCE, () -> CocoSuites.checkDimension(dimension, SOURCE));
        }
    }

    @Nested
    @DisplayName("given a suite name")
    class Suite {
        @Test
        public void bbobIsAccepted() {
            // when / then
            Assertions.assertDoesNotThrow(() -> CocoSuites.checkSuite(PARAMETER, "bbob"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"BBOB", "bbob-constrained", "bbob-biobj", ""})
        public void otherSuiteIsRejected(final String suite) {
            // when / then
            assertRejected(PARAMETER, () -> CocoSuites.checkSuite(PARAMETER, suite));
        }
    }

    @Nested
    @DisplayName("given a suite instance")
    class SuiteInstance {
        @ParameterizedTest
        @ValueSource(strings = {"instances: 1000", "instances: 990-1000", "instances: 5,1000",
                                "instances: 1,2000-2001"})
        public void instanceNumbersAbove999AreRejected(final String instance) {
            // when / then: the run numbers of the experiment have three digits for the instance
            assertRejected("not between 1 and 999", () -> CocoSuites.checkSuiteInstance(PARAMETER, instance));
        }

        @Test
        public void instanceNumbersOfThousandCharactersAreRejected() {
            // given: 499 instance numbers, but more than 999 characters
            final String instance = longNumbers("instances");

            // when / then
            assertRejected("characters", () -> CocoSuites.checkSuiteInstance(PARAMETER, instance));
        }

        @ParameterizedTest
        @ValueSource(strings = {"year: 2008", "year: 1", "year: -1", "year: 02010", "year: abc", "year: 20090",
                                "year 2008 instances: 1-5", "instances: 1-5 year: 2008", "year: 2009 instances: 1-5",
                                "instances: 1-1000", "instances: 1-999,1", "instances: 0", "instances: 5-1",
                                "instances: 99999999999999999999", "instances: 1-", "instances: -5", "instances:",
                                "BBOB"})
        public void otherInstanceIsRejected(final String instance) {
            // when / then
            assertRejected(PARAMETER, () -> CocoSuites.checkSuiteInstance(PARAMETER, instance));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "year: 2009", "year:2009", "year: 2030", "instances: 1-15", "instances: 1-999",
                                "instances: 1-5,7,9-10", " instances: 3 ", "instances: 999", "instances: 5,1-5,999"})
        public void validInstanceIsAccepted(final String instance) {
            // when / then
            Assertions.assertDoesNotThrow(() -> CocoSuites.checkSuiteInstance(PARAMETER, instance));
        }
    }

    @Nested
    @DisplayName("given suite options")
    class SuiteOptions {
        @Test
        public void optionsOfThousandCharactersAreRejected() {
            // given
            final String options = "function_indices: 1" + ",1".repeat(510);

            // when / then
            assertRejected("characters", () -> CocoSuites.checkSuiteOptions(PARAMETER, options));
        }

        @ParameterizedTest
        @ValueSource(strings = {"function_indices: 1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,"
                                + "1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,"
                                + "1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24,1-24",
                                "instance_indices: 1-1000", "function_indices: 1 instance_indices: 1-500,1-500"})
        public void optionsWithThousandNumbersAreRejected(final String options) {
            // when / then
            assertRejected(PARAMETER, () -> CocoSuites.checkSuiteOptions(PARAMETER, options));
        }

        @ParameterizedTest
        @ValueSource(strings = {"dimensions: 4", "dimension_indices: 1", "function_indices: 1 dimensions: 2", "5", ",5",
                                "function_indices: 1 instance_indices: 1 function_indices: 2",
                                "function_indices: 1 function_indices: 2", "x: 1", "function_indices: 1 x: 1",
                                "function_indices 1", "function_indices: 0", "function_indices: 5-1",
                                "function_indices: 1-", "function_indices: 1, 2", "instance_indices: 1;2"})
        public void otherOptionsAreRejected(final String options) {
            // when / then
            assertRejected(PARAMETER, () -> CocoSuites.checkSuiteOptions(PARAMETER, options));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "function_indices: 1-5", "function_indices:1", "instance_indices: 1-3",
                                "function_indices: 1-5 instance_indices: 1-3",
                                "instance_indices: 2 function_indices: 1,3",
                                " function_indices: 1-24,1-24 ",
                                // positions, not instance numbers: no limit of 999 on their values
                                "function_indices: 1-24 instance_indices: 1-15", "instance_indices: 1000-1500"})
        public void validOptionsAreAccepted(final String options) {
            // when / then
            Assertions.assertDoesNotThrow(() -> CocoSuites.checkSuiteOptions(PARAMETER, options));
        }
    }
}
