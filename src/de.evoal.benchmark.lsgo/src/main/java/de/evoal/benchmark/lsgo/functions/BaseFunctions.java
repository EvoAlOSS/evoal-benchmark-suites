package de.evoal.benchmark.lsgo.functions;

import de.evoal.core.api.math.EvoalMath;

/**
 * The base functions and transformations of the CEC 2013 LSGO benchmark (section 2 of the
 *   technical report), ported from the official C++ code ({@code Benchmarks.cpp}), which the
 *   tests compare with. The order of the operations and summations is the one of the C++ code,
 *   so the values differ only by the rounding of the elementary functions.
 *
 * The transformations change their argument. The functions apply the transformations of the
 *   benchmark to their argument, so they change it too.
 *
 * Ported from the CEC 2013 LSGO benchmark, Copyright 2013 Mohammad N. Omidvar and Xiaodong Li,
 *   Simplified BSD License (see META-INF/LICENSE-CEC2013-LSGO.txt).
 */
final class BaseFunctions {
    private BaseFunctions() {
    }

    /**
     * Ackley's function with T_osz, T_asy^0.2 and Lambda^10.
     */
    static double ackley(final double[] x) {
        final int dimension = x.length;
        oscillate(x);
        asymmetrise(x, 0.2);
        condition(x, 10);

        double sum1 = 0.0;
        double sum2 = 0.0;
        for(int i = dimension - 1; i >= 0; i--) {
            sum1 += EvoalMath.square(x[i]);
            sum2 += EvoalMath.cos(2.0 * Math.PI * x[i]);
        }
        final double rootMeanSquare = Math.sqrt(sum1 / dimension);
        final double firstTerm = -20.0 * EvoalMath.exp(-0.2 * rootMeanSquare);
        final double secondTerm = EvoalMath.exp(sum2 / dimension);

        return firstTerm - secondTerm + 20.0 + Math.E;
    }

    /**
     * T_asy^beta: breaks the symmetry of a function.
     */
    static void asymmetrise(final double[] z, final double beta) {
        final int dimension = z.length;
        for(int i = 0; i < dimension; i++) {
            if(z[i] > 0) {
                final double root = Math.sqrt(z[i]);
                final double exponent = 1 + beta * i / ((double) (dimension - 1)) * root;
                z[i] = EvoalMath.pow(z[i], exponent);
            }
        }
    }

    /**
     * Lambda^alpha: creates ill-conditioning (a diagonal matrix with the condition number alpha).
     */
    static void condition(final double[] z, final double alpha) {
        final int dimension = z.length;
        for(int i = 0; i < dimension; i++) {
            z[i] = z[i] * EvoalMath.pow(alpha, 0.5 * i / ((double) (dimension - 1)));
        }
    }

    /**
     * Elliptic function with T_osz.
     */
    static double elliptic(final double[] x) {
        final int dimension = x.length;
        oscillate(x);

        double result = 0.0;
        for(int i = 0; i < dimension; i++) {
            result += EvoalMath.pow(1.0e6, i / ((double) (dimension - 1))) * x[i] * x[i];
        }
        return result;
    }

    /**
     * T_osz: creates smooth local irregularities.
     */
    static void oscillate(final double[] z) {
        for(int i = 0; i < z.length; i++) {
            final double x = z[i];
            if(x != 0) {
                final double magnitude = Math.abs(x);
                final double hat = EvoalMath.log(magnitude);
                final double c1 = x > 0 ? 10 : 5.5;
                final double c2 = x > 0 ? 7.9 : 3.1;
                final double oscillation = EvoalMath.sin(c1 * hat) + EvoalMath.sin(c2 * hat);
                z[i] = Math.signum(x) * EvoalMath.exp(hat + 0.049 * oscillation);
            } else {
                z[i] = 0;
            }
        }
    }

    /**
     * Rastrigin's function with T_osz, T_asy^0.2 and Lambda^10.
     */
    static double rastrigin(final double[] x) {
        oscillate(x);
        asymmetrise(x, 0.2);
        condition(x, 10);

        double sum = 0;
        for(int i = x.length - 1; i >= 0; i--) {
            sum += EvoalMath.square(x[i]) - 10.0 * EvoalMath.cos(2 * Math.PI * x[i]) + 10.0;
        }
        return sum;
    }

    /**
     * Rosenbrock's function.
     */
    static double rosenbrock(final double[] x) {
        double s = 0.0;
        for(int j = x.length - 2; j >= 0; j--) {
            double t = EvoalMath.square(x[j]) - x[j + 1];
            s += 100.0 * t * t;
            t = x[j] - 1.0;
            s += EvoalMath.square(t);
        }
        return s;
    }

    /**
     * @return the product of the rotation matrix and the vector.
     */
    static double[] rotate(final double[][] rotation, final double[] z) {
        final int dimension = z.length;
        final double[] result = new double[dimension];
        for(int i = dimension - 1; i >= 0; i--) {
            result[i] = 0;
            for(int j = dimension - 1; j >= 0; j--) {
                result[i] += z[j] * rotation[i][j];
            }
        }
        return result;
    }

    /**
     * Schwefel's problem 1.2 with T_osz and T_asy^0.2.
     */
    static double schwefel(final double[] x) {
        oscillate(x);
        asymmetrise(x, 0.2);

        double s1 = 0;
        double s2 = 0;
        for(final double value : x) {
            s1 += value;
            s2 += EvoalMath.square(s1);
        }
        return s2;
    }

    /**
     * Sphere function.
     */
    static double sphere(final double[] x) {
        double sum = 0;
        for(int i = x.length - 1; i >= 0; i--) {
            sum += EvoalMath.square(x[i]);
        }
        return sum;
    }
}
