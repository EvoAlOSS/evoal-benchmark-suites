package de.evoal.benchmark.coco.experiment;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Checks the run numbers of COCO problems: they follow from function, dimension, instance and
 *   repetition, and no two problems share one.
 */
public class CocoRunNumbersTest {
    @Nested
    @DisplayName("given a problem id of the suite bbob")
    class ProblemOfBbob {
        @Test
        public void largestFieldsStayApart() {
            // when
            final long largest = CocoRunNumbers.runNumber("bbob_f024_i999_d40", 40, 2);
            final long nextDimension = CocoRunNumbers.runNumber("bbob_f001_i01_d40", 40, 2);
            final long nextRepetition = CocoRunNumbers.runNumber("bbob_f001_i01_d02", 2, 3);

            // then
            Assertions.assertEquals(240_024_999L, largest);
            Assertions.assertEquals(240_001_001L, nextDimension);
            Assertions.assertEquals(302_001_001L, nextRepetition);
        }

        @ParameterizedTest
        @CsvSource({
                "bbob_f007_i03_d05, 5, 0, 5007003",
                "bbob_f007_i03_d05, 5, 1, 105007003",
                "bbob_f001_i110_d02, 2, 0, 2001110",
                "bbob_f024_i15_d40, 40, 0, 40024015",
                "bbob_f001_i01_d02, 2, 2, 202001001"})
        public void runNumberFollowsFromTheProblem(final String problemId, final int dimension, final int repetition,
                                                   final long expected) {
            // when
            final long runNumber = CocoRunNumbers.runNumber(problemId, dimension, repetition);

            // then
            Assertions.assertEquals(expected, runNumber);
        }
    }

    @Nested
    @DisplayName("given a problem that has no run number of its own")
    class ProblemWithoutRunNumber {
        @Test
        public void dimensionOutsideItsDigitsIsRejected() {
            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> CocoRunNumbers.runNumber("bbob_f001_i01_d100", 100, 0));

            // then
            Assertions.assertTrue(failure.getMessage().contains("dimension 100"), failure.getMessage());
        }

        @Test
        public void dimensionThatDiffersFromTheIdIsRejected() {
            // when / then
            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> CocoRunNumbers.runNumber("bbob_f007_i03_d05", 10, 0));
        }

        @ParameterizedTest
        @ValueSource(strings = {"bbob_f007_i1000_d05", "bbob_f1000_i03_d05", "bbob_f000_i03_d05", "bbob_f007_i00_d05"})
        public void fieldOutsideItsDigitsIsRejected(final String problemId) {
            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> CocoRunNumbers.runNumber(problemId, 5, 0));

            // then
            Assertions.assertTrue(failure.getMessage().contains("is not between 1 and"), failure.getMessage());
        }

        @ParameterizedTest
        @ValueSource(strings = {"bbob-biobj_f01_i01_d02", "bbob_f007_i03", "bbob_f7_i3_d5x", "", "BBOB_F007_I03_D05"})
        public void idOfAnotherFormIsRejected(final String problemId) {
            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> CocoRunNumbers.runNumber(problemId, 5, 0));

            // then
            Assertions.assertTrue(failure.getMessage().contains("is not one of the suite 'bbob'"),
                                  failure.getMessage());
        }

        @Test
        public void negativeRepetitionIsRejected() {
            // when / then
            Assertions.assertThrows(IllegalArgumentException.class,
                                    () -> CocoRunNumbers.runNumber("bbob_f007_i03_d05", 5, -1));
        }
    }
}
