package de.evoal.benchmark.coco.main;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The inputs of COCO's suites that the plugin supports, checked before COCO's C code gets them.
 *   COCO fails on many invalid inputs (a {@code CocoException} of the binding) with a message
 *   that does not name EvoAl's parameter, e.g., on an unknown suite, a BBOB year before 2009, 1000
 *   or more instance numbers or a dimension that BBOB does not have. Every check throws an
 *   {@link IllegalArgumentException} whose message names the parameter.
 */
public final class CocoSuites {
    /**
     * The dimensions of the BBOB suite.
     */
    public static final List<Integer> DIMENSIONS = List.of(2, 3, 5, 10, 20, 40);

    /**
     * The first year of the BBOB instances. COCO fails for the years 1 to 2008 and for
     *   negative years.
     */
    public static final int FIRST_YEAR = 2009;

    /**
     * The keys of the suite options that the plugin accepts.
     */
    private static final String INDEX_KEYS = "function_indices|instance_indices";

    /**
     * The largest number of {@code function_indices:} and {@code instance_indices:}: COCO reads
     *   them as ints.
     */
    private static final long LARGEST_INDEX = Integer.MAX_VALUE;

    /**
     * The largest instance number of {@code instances:}. COCO has no limit, but the run numbers of
     *   the experiment have three digits for the instance ({@code CocoRunNumbers}).
     */
    public static final int LARGEST_INSTANCE = 999;

    /**
     * COCO copies the suite instance and the suite options with {@code coco_strdupf}, which ends the
     *   process if a string has 220 characters or more. This is below the sizes of COCO's buffers
     *   for the values (1000 characters for {@code instances:}, {@code COCO_PATH_MAX + 1} for the
     *   options).
     */
    private static final int MAXIMUM_LENGTH_FOR_COCO = 219;

    /**
     * The experiment passes the suite options with {@code " dimensions: <dimension>"} (15
     *   characters at most) appended, see {@link #MAXIMUM_LENGTH_FOR_COCO}.
     */
    private static final int MAXIMUM_LENGTH_OF_OPTIONS = MAXIMUM_LENGTH_FOR_COCO - 15;

    /**
     * COCO fails for 1000 or more numbers in {@code instances:},
     *   {@code function_indices:} or {@code instance_indices:} ({@code COCO_MAX_INSTANCES}).
     */
    public static final int MAXIMUM_NUMBER_OF_INSTANCES = 999;

    /**
     * Numbers and ranges of numbers, separated by commas, e.g. {@code 1-5,7,9-10}.
     */
    private static final String NUMBERS = "\\d+(?:-\\d+)?(?:,\\d+(?:-\\d+)?)*";

    /**
     * The value of {@code instances:}.
     */
    private static final Pattern INSTANCES = Pattern.compile("instances:\\s*(" + NUMBERS + ")");

    /**
     * A number or a range of numbers, e.g. {@code 7} or {@code 1-15}.
     */
    private static final Pattern RANGE = Pattern.compile("(\\d+)(?:-(\\d+))?");

    /**
     * The suite whose problems the plugin's problem modules describe.
     */
    public static final String SUITE = "bbob";

    /**
     * A suite option that the plugin accepts, e.g. {@code function_indices: 1-5}.
     */
    private static final String SUITE_OPTION = "(" + INDEX_KEYS + "):\\s*(" + NUMBERS + ")";

    /**
     * The suite options: {@code function_indices:} and {@code instance_indices:} with numbers,
     *   each at most once. COCO finds its keys anywhere in the options and reads the value of a
     *   key up to the next letter, so other text could change the dimension of the experiment
     *   or overflow COCO's buffer for the warning about unknown keys.
     */
    private static final Pattern SUITE_OPTIONS = Pattern.compile(SUITE_OPTION + "(?:\\s+" + SUITE_OPTION + ")?");

    /**
     * The value of {@code year:}: a decimal year with four digits. COCO reads the year with
     *   {@code %i}, so a leading zero would make it an octal number.
     */
    private static final Pattern YEAR = Pattern.compile("year:\\s*([1-9]\\d{3})");

    private CocoSuites() {
    }

    /**
     * Checks that BBOB has the dimension.
     *
     * @param dimension The dimension.
     * @param source Where the dimension comes from, e.g. the number of search features of a
     *   configuration.
     * @throws IllegalArgumentException if BBOB has no such dimension.
     */
    public static void checkDimension(final int dimension, final String source) {
        if(DIMENSIONS.contains(dimension)) {
            return;
        }

        throw new IllegalArgumentException("The COCO suite '" + SUITE + "' has no dimension " + dimension
                                           + " (" + source + "). Its dimensions are 2, 3, 5, 10, 20 and 40.");
    }

    /**
     * Checks the numbers of a key: from 1 to the largest number, ranges ascending, fewer than
     *   1000 numbers.
     *
     * @param parameter The parameter whose value contains the key.
     * @param key The key, e.g. {@code instances}.
     * @param numbers The numbers and ranges of the key.
     * @param largest The largest number of the key.
     */
    private static void checkNumbers(final String parameter, final String key, final String numbers,
                                     final long largest) {
        long count = 0;
        for(final String range : numbers.split(",")) {
            count += countNumbers(parameter, key, range, largest);
        }

        if(count > MAXIMUM_NUMBER_OF_INSTANCES) {
            throw new IllegalArgumentException("'" + key + "' (" + parameter + ") has " + count + " numbers. COCO "
                                               + "allows at most " + MAXIMUM_NUMBER_OF_INSTANCES + ".");
        }
    }

    /**
     * Checks that the plugin supports the suite.
     *
     * @param parameter The parameter that names the suite, e.g. {@code coco:suite}.
     * @param suite The name of the suite.
     * @throws IllegalArgumentException if the suite is not {@value #SUITE}.
     */
    public static void checkSuite(final String parameter, final String suite) {
        if(SUITE.equals(suite)) {
            return;
        }

        throw new IllegalArgumentException("The COCO suite '" + suite + "' (" + parameter + ") is not supported. "
                                           + "The plugin supports the suite '" + SUITE + "'.");
    }

    /**
     * Checks COCO's suite instance: empty, {@code year: <year>} with a year from
     *   {@value #FIRST_YEAR} on, or {@code instances: <numbers>} with fewer than 1000
     *   instance numbers from 1 to {@value #LARGEST_INSTANCE}, e.g. {@code instances: 1-5,7}, at
     *   most {@value #MAXIMUM_LENGTH_FOR_COCO} characters.
     *
     * @param parameter The parameter of the suite instance, e.g. {@code coco:suite-instance}.
     * @param instance The suite instance.
     * @throws IllegalArgumentException if the suite instance has another form or is too long for
     *   COCO.
     */
    public static void checkSuiteInstance(final String parameter, final String instance) {
        // COCO gets the suite instance as it is
        if(instance.length() > MAXIMUM_LENGTH_FOR_COCO) {
            throw new IllegalArgumentException("The COCO suite instance (" + parameter + ") has " + instance.length()
                                               + " characters. COCO reads at most " + MAXIMUM_LENGTH_FOR_COCO + ".");
        }

        final String trimmed = instance.trim();
        if(trimmed.isEmpty()) {
            return;
        }

        final Matcher year = YEAR.matcher(trimmed);
        if(year.matches()) {
            final String yearText = year.group(1);
            final int yearNumber = Integer.parseInt(yearText);
            checkYear(parameter, yearNumber);

            return;
        }

        final Matcher instances = INSTANCES.matcher(trimmed);
        if(instances.matches()) {
            final String numbers = instances.group(1);
            // the run numbers of the experiment have three digits for the instance
            checkNumbers(parameter, "instances", numbers, LARGEST_INSTANCE);

            return;
        }

        throw new IllegalArgumentException("The COCO suite instance '" + instance + "' (" + parameter + ") is neither "
                                           + "'year: <year>' nor 'instances: <numbers>', e.g. 'year: 2009' or "
                                           + "'instances: 1-15'.");
    }

    /**
     * Checks COCO's suite options: empty, or {@code function_indices: <numbers>} and
     *   {@code instance_indices: <numbers>}, each at most once and with fewer than 1000 numbers,
     *   e.g. {@code function_indices: 1-5 instance_indices: 1-3}, at most
     *   {@value #MAXIMUM_LENGTH_OF_OPTIONS} characters without the spaces around them. The
     *   experiment sets the dimension, so the options cannot select dimensions.
     *
     * @param parameter The parameter of the suite options, e.g. {@code coco:suite-options}.
     * @param options The suite options.
     * @throws IllegalArgumentException if the options have another form or are too long for
     *   COCO.
     */
    public static void checkSuiteOptions(final String parameter, final String options) {
        // the experiment passes the trimmed options and the dimension
        final String trimmed = options.trim();
        if(trimmed.length() > MAXIMUM_LENGTH_OF_OPTIONS) {
            throw new IllegalArgumentException("The COCO suite options (" + parameter + ") have " + trimmed.length()
                                               + " characters without the spaces around them. With the dimension, "
                                               + "COCO reads at most " + MAXIMUM_LENGTH_OF_OPTIONS + ".");
        }

        if(trimmed.isEmpty()) {
            return;
        }

        final Matcher matcher = SUITE_OPTIONS.matcher(trimmed);
        if(!matcher.matches()) {
            throw new IllegalArgumentException("The COCO suite options '" + options + "' (" + parameter + ") are not "
                                               + "'function_indices: <numbers>' and 'instance_indices: <numbers>', "
                                               + "e.g. 'function_indices: 1-5 instance_indices: 1-3'. The experiment "
                                               + "sets the dimension of every configuration.");
        }

        final String firstKey = matcher.group(1);
        final String secondKey = matcher.group(3);
        if(firstKey.equals(secondKey)) {
            throw new IllegalArgumentException("The COCO suite options '" + options + "' (" + parameter + ") have '"
                                               + firstKey + "' twice.");
        }

        final String firstNumbers = matcher.group(2);
        checkNumbers(parameter, firstKey, firstNumbers, LARGEST_INDEX);
        if(secondKey != null) {
            final String secondNumbers = matcher.group(4);
            checkNumbers(parameter, secondKey, secondNumbers, LARGEST_INDEX);
        }
    }

    /**
     * Checks the year of {@code year:}.
     */
    private static void checkYear(final String parameter, final int year) {
        if(year >= FIRST_YEAR) {
            return;
        }

        throw new IllegalArgumentException("The COCO suite instance (" + parameter + ") has the year " + year
                                           + ", but the BBOB instances start in " + FIRST_YEAR + ".");
    }

    /**
     * @return The count of numbers of a range ({@code 1-15}) or a single number.
     */
    private static long countNumbers(final String parameter, final String key, final String range,
                                     final long largest) {
        final Matcher matcher = RANGE.matcher(range);
        if(!matcher.matches()) {
            throw new IllegalStateException("'" + range + "' is not a range of numbers.");
        }

        final String first = matcher.group(1);
        final String last = matcher.group(2) == null ? first : matcher.group(2);
        final long firstNumber = toNumber(parameter, key, first, largest);
        final long lastNumber = toNumber(parameter, key, last, largest);
        if(firstNumber > lastNumber) {
            throw new IllegalArgumentException("The range " + range + " of '" + key + "' (" + parameter
                                               + ") is descending.");
        }

        return lastNumber - firstNumber + 1;
    }

    /**
     * @return The number.
     * @throws IllegalArgumentException if it is 0 or larger than the largest number.
     */
    private static long toNumber(final String parameter, final String key, final String number, final long largest) {
        // numbers with more digits do not fit into a long, and they are too large anyway
        final boolean tooLong = number.length() > 18;
        final long value = tooLong ? Long.MAX_VALUE : Long.parseLong(number);
        final boolean outOfRange = value < 1 || value > largest;
        if(outOfRange) {
            throw new IllegalArgumentException("The number " + number + " of '" + key + "' (" + parameter
                                               + ") is not between 1 and " + largest + ".");
        }

        return value;
    }
}
