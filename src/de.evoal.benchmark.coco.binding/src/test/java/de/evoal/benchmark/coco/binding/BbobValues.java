package de.evoal.benchmark.coco.binding;

import java.util.ArrayList;
import java.util.List;

/**
 * The values of the BBOB functions at fixed points, for {@link BbobValuesTest}: every function f1
 *   to f24 in the dimensions {@value #SMALL_DIMENSION} and {@value #LARGE_DIMENSION}, instance 1,
 *   at three points. It calls the natives directly, so with {@code --coco-natives-only} it also runs
 *   with a library built before the binding's own natives (to compare libraries).
 * <p>
 * {@link #main(String[])} prints the table in the format of the reference file
 *   {@value BbobValuesTest#REFERENCE_FILE}: one line per value, {@code f d point value}, the value
 *   as a hexadecimal double ({@link Double#toHexString(double)}).
 */
public final class BbobValues {
    private static final int FUNCTIONS = 24;

    static final int LARGE_DIMENSION = 10;

    static final int POINTS = 3;

    static final int SMALL_DIMENSION = 2;

    private BbobValues() {
    }

    /**
     * @param ownNatives whether the library has the binding's own natives: then the strings are
     *   released ({@code evoalGetSuite}) and the problems freed ({@code cocoProblemFree}). A library
     *   built before them has only COCO's natives.
     * @return the values of the table, computed with the loaded library
     */
    static List<Value> compute(final boolean ownNatives) {
        if(ownNatives) {
            CocoJNI.evoalSetLogLevel("error");
        } else {
            CocoJNI.cocoSetLogLevel("error");
        }
        final List<Value> values = new ArrayList<>();
        for(final int dimension : new int[] {SMALL_DIMENSION, LARGE_DIMENSION}) {
            for(int function = 1; function <= FUNCTIONS; function++) {
                final String options = "dimensions: " + dimension + " function_indices: " + function;
                final long suite = ownNatives ? CocoJNI.evoalGetSuite("bbob", "instances: 1", options)
                                              : CocoJNI.cocoGetSuite("bbob", "instances: 1", options);
                try {
                    final long problem = CocoJNI.cocoSuiteGetProblemByFuncDimInst(suite, function, dimension, 1);
                    try {
                        for(int point = 0; point < POINTS; point++) {
                            final double[] x = point(point, dimension);
                            final double value = CocoJNI.cocoEvaluateFunction(problem, x)[0];
                            values.add(new Value(function, dimension, point, value));
                        }
                    } finally {
                        if(ownNatives) {
                            CocoJNI.cocoProblemFree(problem);
                        }
                    }
                } finally {
                    CocoJNI.cocoFinalizeSuite(suite);
                }
            }
        }
        return values;
    }

    /**
     * Prints the table.
     *
     * @param arguments {@code --coco-natives-only} for a library built before the binding's own
     *   natives
     */
    public static void main(final String[] arguments) {
        final boolean ownNatives = !List.of(arguments).contains("--coco-natives-only");
        for(final Value value : compute(ownNatives)) {
            final String line = value.line();
            System.out.println(line);
        }
    }

    /**
     * @return the point with the number {@code point} in the dimension: the origin, a point of
     *   {@code 4 sin(i + 1)}, and a line from -3 to 3 through the coordinates
     */
    static double[] point(final int point, final int dimension) {
        final double[] x = new double[dimension];
        for(int i = 0; i < dimension; i++) {
            x[i] = switch(point) {
                case 0 -> 0.0;
                case 1 -> 4.0 * Math.sin(i + 1.0);
                default -> -3.0 + 6.0 * i / (dimension - 1.0);
            };
        }
        return x;
    }

    /**
     * One value of the table.
     *
     * @param function the BBOB function (1 to 24)
     * @param dimension the dimension
     * @param point the number of the point (0 to {@value #POINTS} - 1)
     * @param value the function value
     */
    record Value(int function, int dimension, int point, double value) {
        String line() {
            return function + " " + dimension + " " + point + " " + Double.toHexString(value);
        }

        static Value parse(final String line) {
            final String[] fields = line.trim().split("\\s+");
            final int function = Integer.parseInt(fields[0]);
            final int dimension = Integer.parseInt(fields[1]);
            final int point = Integer.parseInt(fields[2]);
            final double value = Double.parseDouble(fields[3]);

            return new Value(function, dimension, point, value);
        }
    }
}
