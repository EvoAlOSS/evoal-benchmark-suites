package de.evoal.benchmark.lsgo.functions;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToDoubleFunction;

/**
 * One of the 15 functions of the CEC 2013 special session on large-scale global optimisation
 *   (X. Li, K. Tang, M. N. Omidvar, Z. Yang, K. Qin: Benchmark Functions for the CEC'2013
 *   Special Session and Competition on Large-Scale Global Optimization, RMIT University, 2013):
 * <ol>
 *   <li>fully separable: f1 elliptic, f2 Rastrigin, f3 Ackley</li>
 *   <li>partially separable with a separable subcomponent (seven rotated subcomponents and the
 *     remaining variables): f4 elliptic, f5 Rastrigin, f6 Ackley, f7 Schwefel (the remaining
 *     variables: sphere)</li>
 *   <li>partially separable without a separable subcomponent (20 rotated subcomponents):
 *     f8 elliptic, f9 Rastrigin, f10 Ackley, f11 Schwefel</li>
 *   <li>overlapping: f12 Rosenbrock, f13 Schwefel with conforming and f14 Schwefel with
 *     conflicting overlapping subcomponents (neighbouring subcomponents share 5 variables)</li>
 *   <li>fully non-separable: f15 Schwefel</li>
 * </ol>
 * The functions have 1000 variables, f13 and f14 have 905. The values are those of the official
 *   C++ code, with its data in full precision. The variables are not checked against the bounds,
 *   as in the C++ code. A function is immutable and can be evaluated by several threads at once.
 *
 * Ported from the CEC 2013 LSGO benchmark, Copyright 2013 Mohammad N. Omidvar and Xiaodong Li,
 *   Simplified BSD License (see META-INF/LICENSE-CEC2013-LSGO.txt).
 */
public final class LsgoFunction {
    /**
     * The number of functions of the benchmark.
     */
    public static final int FUNCTION_COUNT = 15;

    private static final Map<Integer, LsgoFunction> FUNCTIONS = new ConcurrentHashMap<>();

    private final LsgoData data;

    private final int dimension;

    private final int number;

    private final ToDoubleFunction<double[]> value;

    private LsgoFunction(final int number) {
        this.number = number;
        data = LsgoData.read(number);
        dimension = (number == 13 || number == 14) ? 905 : 1000;
        value = definition(number);
    }

    /**
     * f14: the subcomponents take the variables as in f13, but every subcomponent has its own
     *   shift (xopt has one entry per variable of every subcomponent, 1000 in all), so the shared
     *   variables have different optima in the two subcomponents.
     */
    private double conflictingSubcomponents(final double[] x, final ToDoubleFunction<double[]> function) {
        final int[] permutation = data.permutation();
        final double[] shift = data.shift();
        final int[] sizes = data.sizes();
        final double[] weights = data.weights();
        final int overlap = data.overlap();

        double result = 0.0;
        int start = 0;
        for(int i = 0; i < sizes.length; i++) {
            final int from = start - i * overlap;
            final double[] z = new double[sizes[i]];
            for(int j = 0; j < sizes[i]; j++) {
                z[j] = x[permutation[from + j]] - shift[start + j];
            }
            final double[][] rotation = data.rotation(sizes[i]);
            final double[] rotated = BaseFunctions.rotate(rotation, z);
            result += weights[i] * function.applyAsDouble(rotated);
            start += sizes[i];
        }
        return result;
    }

    /**
     * f13: subcomponent i takes the variables from {@code c_i - i * m} on, where c_i is the sum of
     *   the sizes of the subcomponents before it, so neighbouring subcomponents share m variables
     *   with the same shift.
     */
    private double conformingSubcomponents(final double[] x, final ToDoubleFunction<double[]> function) {
        final double[] z = shifted(x);
        final int[] sizes = data.sizes();
        final double[] weights = data.weights();
        final int overlap = data.overlap();

        double result = 0.0;
        int start = 0;
        for(int i = 0; i < sizes.length; i++) {
            final int from = start - i * overlap;
            final double[][] rotation = data.rotation(sizes[i]);
            final double[] subcomponent = permuted(z, from, from + sizes[i]);
            final double[] rotated = BaseFunctions.rotate(rotation, subcomponent);
            result += weights[i] * function.applyAsDouble(rotated);
            start += sizes[i];
        }
        return result;
    }

    /**
     * @return the definition of the function with the number, as in the technical report
     */
    private ToDoubleFunction<double[]> definition(final int number) {
        return switch(number) {
            case 1 -> x -> BaseFunctions.elliptic(shifted(x));
            case 2 -> x -> BaseFunctions.rastrigin(shifted(x));
            case 3 -> x -> BaseFunctions.ackley(shifted(x));
            case 4 -> x -> subcomponentsAndRest(x, BaseFunctions::elliptic, BaseFunctions::elliptic);
            case 5 -> x -> subcomponentsAndRest(x, BaseFunctions::rastrigin, BaseFunctions::rastrigin);
            case 6 -> x -> subcomponentsAndRest(x, BaseFunctions::ackley, BaseFunctions::ackley);
            case 7 -> x -> subcomponentsAndRest(x, BaseFunctions::schwefel, BaseFunctions::sphere);
            case 8 -> x -> subcomponents(x, BaseFunctions::elliptic);
            case 9 -> x -> subcomponents(x, BaseFunctions::rastrigin);
            case 10 -> x -> subcomponents(x, BaseFunctions::ackley);
            case 11 -> x -> subcomponents(x, BaseFunctions::schwefel);
            case 12 -> x -> BaseFunctions.rosenbrock(shifted(x));
            case 13 -> x -> conformingSubcomponents(x, BaseFunctions::schwefel);
            case 14 -> x -> conflictingSubcomponents(x, BaseFunctions::schwefel);
            case 15 -> x -> BaseFunctions.schwefel(shifted(x));
            default -> throw new IllegalArgumentException("Unknown function " + number + ".");
        };
    }

    /**
     * @return the number of variables.
     */
    public int dimension() {
        return dimension;
    }

    /**
     * @return the lower bound of every variable.
     */
    public double lowerBound() {
        return data.lowerBound();
    }

    /**
     * @return the number of the function, 1 to 15.
     */
    public int number() {
        return number;
    }

    /**
     * @param number the number of the function, 1 to 15.
     * @return the function. Its data are read once.
     */
    public static LsgoFunction of(final int number) {
        if(number < 1 || number > FUNCTION_COUNT) {
            throw new IllegalArgumentException("The CEC 2013 LSGO benchmark has the functions 1 to " + FUNCTION_COUNT
                    + ", not " + number + ".");
        }
        return FUNCTIONS.computeIfAbsent(number, LsgoFunction::new);
    }

    /**
     * @return the variables {@code z[p[from]], ..., z[p[to - 1]]}.
     */
    private double[] permuted(final double[] z, final int from, final int to) {
        final int[] permutation = data.permutation();
        final double[] result = new double[to - from];
        for(int j = from; j < to; j++) {
            result[j - from] = z[permutation[j]];
        }
        return result;
    }

    /**
     * @return x - xopt
     */
    private double[] shifted(final double[] x) {
        final double[] shift = data.shift();
        final double[] result = new double[dimension];
        for(int i = 0; i < dimension; i++) {
            result[i] = x[i] - shift[i];
        }
        return result;
    }

    /**
     * The groups of interacting variables of the function: the rotated subcomponents of f4 to
     *   f11, f13 and f14, in the order of the subcomponents. The remaining variables of f4 to f7
     *   are separable and form no subcomponent. In f13 and f14, neighbouring subcomponents share
     *   5 variables. f1 to f3 are fully separable, f12 and f15 fully non-separable. They have no
     *   subcomponents.
     *
     * @return the 0-based indices of the variables of every subcomponent, in the order in which
     *   the subcomponent takes them.
     */
    public List<List<Integer>> subcomponents() {
        final int[] sizes = data.sizes();
        if(sizes == null) {
            return List.of();
        }

        final int[] permutation = data.permutation();
        final List<List<Integer>> result = new ArrayList<>();
        int start = 0;
        for(int i = 0; i < sizes.length; i++) {
            final int from = start - i * data.overlap();
            final List<Integer> variables = new ArrayList<>();
            for(int j = from; j < from + sizes[i]; j++) {
                variables.add(permutation[j]);
            }
            final List<Integer> subcomponent = List.copyOf(variables);
            result.add(subcomponent);
            start += sizes[i];
        }
        return List.copyOf(result);
    }

    /**
     * f8 to f11: the weighted rotated subcomponents.
     */
    private double subcomponents(final double[] x, final ToDoubleFunction<double[]> function) {
        final double[] z = shifted(x);
        final int[] sizes = data.sizes();
        final double[] weights = data.weights();

        double result = 0.0;
        int start = 0;
        for(int i = 0; i < sizes.length; i++) {
            final double[][] rotation = data.rotation(sizes[i]);
            final double[] subcomponent = permuted(z, start, start + sizes[i]);
            final double[] rotated = BaseFunctions.rotate(rotation, subcomponent);
            result += weights[i] * function.applyAsDouble(rotated);
            start += sizes[i];
        }
        return result;
    }

    /**
     * f4 to f7: the weighted rotated subcomponents and the remaining variables, unweighted and
     *   not rotated.
     */
    private double subcomponentsAndRest(final double[] x,
                                        final ToDoubleFunction<double[]> function,
                                        final ToDoubleFunction<double[]> rest) {
        final double[] z = shifted(x);
        final int[] sizes = data.sizes();
        final double[] weights = data.weights();

        double result = 0.0;
        int start = 0;
        for(int i = 0; i < sizes.length; i++) {
            final double[][] rotation = data.rotation(sizes[i]);
            final double[] subcomponent = permuted(z, start, start + sizes[i]);
            final double[] rotated = BaseFunctions.rotate(rotation, subcomponent);
            result += weights[i] * function.applyAsDouble(rotated);
            start += sizes[i];
        }
        final double[] remaining = permuted(z, start, dimension);
        result += rest.applyAsDouble(remaining);
        return result;
    }

    /**
     * @return the upper bound of every variable.
     */
    public double upperBound() {
        return data.upperBound();
    }

    /**
     * @param x the variables x_1 to x_D, which are not changed.
     * @return the value of the function (to be minimised, 0 at the optimum).
     */
    public double value(final double[] x) {
        if(x.length != dimension) {
            throw new IllegalArgumentException("Function f" + number + " has " + dimension + " variables, not "
                    + x.length + ".");
        }
        return value.applyAsDouble(x);
    }
}
