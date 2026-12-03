package de.evoal.benchmark.coco.experiment;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import de.evoal.benchmark.coco.main.CocoSuites;

/**
 * The run numbers of the COCO experiment. EvoAl derives the random numbers of a run from the seed
 *   and the run number, so the run number of a problem follows from the problem alone:
 *   {@code repetition · 10^8 + dimension · 10^6 + function · 10^3 + instance}. Function 7,
 *   instance 3 in dimension 5 is run 5007003 in every experiment, whatever the filters, the suite
 *   instance or the order of the configurations, so a problem can be run again alone with the
 *   same random numbers.
 * <p>
 * The repetition counts the runs of the same function instance in a configuration, 0 for the
 *   first. Only a suite instance that repeats instance numbers has repetitions, e.g. BBOB's
 *   {@code year: 2009} ({@code 1-5,1-5,1-5}): its second run of instance 3 of function 7 in
 *   dimension 5 is run 105007003. The BBOB 2009 setup calls every run on an instance a trial (N.
 *   Hansen, A. Auger, S. Finck, R. Ros: Real-Parameter Black-Box Optimization Benchmarking 2009:
 *   Experimental Setup, INRIA RR-6828, 2009, HAL inria-00362649), and COCO's post-processing calls
 *   the runs of one instance its repetitions.
 * <p>
 * Function, instance and dimension come from COCO's problem id of the suite {@code bbob}
 *   ({@code bbob_f007_i03_d05}). Every field is checked, so no two problems share a run number.
 */
public final class CocoRunNumbers {
    private static final long DIMENSION_FACTOR = 1_000_000L;

    private static final long FUNCTION_FACTOR = 1_000L;

    /**
     * The largest dimension that fits into its two digits.
     */
    private static final int LARGEST_DIMENSION = 99;

    /**
     * The largest function number that fits into its three digits.
     */
    private static final int LARGEST_FUNCTION = 999;

    /**
     * The id of a problem of COCO's suite {@code bbob}: function, instance and dimension.
     */
    private static final Pattern PROBLEM_ID = Pattern.compile("bbob_f(\\d{1,9})_i(\\d{1,9})_d(\\d{1,9})");

    private static final long REPETITION_FACTOR = 100_000_000L;

    private CocoRunNumbers() {
    }

    /**
     * Checks that the value of a field of the run number lies between 1 and its largest value.
     *
     * @throws IllegalArgumentException if it does not
     */
    private static void checkField(final String problemId, final String field, final long value, final long largest) {
        if(value >= 1 && value <= largest) {
            return;
        }

        throw new IllegalArgumentException("The " + field + " " + value + " of the COCO problem " + problemId
                                           + " is not between 1 and " + largest + ", so the problem has no run "
                                           + "number of its own.");
    }

    /**
     * Returns the run number of a run of the problem.
     *
     * @param problemId COCO's id of the problem, e.g. {@code bbob_f007_i03_d05}
     * @param dimension the dimension of the problem, which has to be the one of the id
     * @param repetition the repetition of the function instance in the configuration, 0 for the
     *   first run
     * @return the run number
     * @throws IllegalArgumentException if the id is not one of the suite {@code bbob}, its
     *   dimension is not the given one, or a field does not fit into its digits
     */
    public static long runNumber(final String problemId, final int dimension, final int repetition) {
        final Matcher matcher = PROBLEM_ID.matcher(problemId);
        if(!matcher.matches()) {
            throw new IllegalArgumentException("The COCO problem id '" + problemId + "' is not one of the suite '"
                                               + CocoSuites.SUITE + "' (bbob_f<function>_i<instance>_d<dimension>), "
                                               + "so the problem has no run number.");
        }

        final String functionDigits = matcher.group(1);
        final String instanceDigits = matcher.group(2);
        final String dimensionDigits = matcher.group(3);
        final long function = Long.parseLong(functionDigits);
        final long instance = Long.parseLong(instanceDigits);
        final long idDimension = Long.parseLong(dimensionDigits);
        if(idDimension != dimension) {
            throw new IllegalArgumentException("The COCO problem " + problemId + " has the dimension " + dimension
                                               + ", not the one of its id.");
        }
        if(repetition < 0) {
            throw new IllegalArgumentException("The repetition " + repetition + " of the COCO problem " + problemId
                                               + " is negative.");
        }
        checkField(problemId, "function", function, LARGEST_FUNCTION);
        checkField(problemId, "instance", instance, CocoSuites.LARGEST_INSTANCE);
        checkField(problemId, "dimension", idDimension, LARGEST_DIMENSION);

        return repetition * REPETITION_FACTOR + idDimension * DIMENSION_FACTOR + function * FUNCTION_FACTOR + instance;
    }
}
