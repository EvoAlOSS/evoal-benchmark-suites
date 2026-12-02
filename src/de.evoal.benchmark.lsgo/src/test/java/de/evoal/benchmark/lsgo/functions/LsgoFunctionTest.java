package de.evoal.benchmark.lsgo.functions;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Compares the functions with the values of the official C++ code (reference-values.csv, written
 *   by reference/create-reference-values.sh). The points are explained in reference-values.cpp.
 */
public class LsgoFunctionTest {
    /**
     * The C++ code uses the platform's libm, the plugin EvoalMath. The elementary functions differ
     *   by a few ulp, which the transformations and sums carry into the value. The largest
     *   relative difference of the reference values is 1.3e-13 (f10 at grid-3).
     */
    private static final double RELATIVE_TOLERANCE = 1e-12;

    /**
     * For values near 0: at the optimum, the values are rounding errors (up to 2e-9 for f10),
     *   which the plugin computes exactly as the C++ code.
     */
    private static final double ABSOLUTE_TOLERANCE = 1e-12;

    record Reference(int function, String point, double value) {
        @Override
        public String toString() {
            return "f" + function + " at " + point;
        }
    }

    static List<Reference> references() throws IOException {
        final List<Reference> result = new ArrayList<>();

        try (InputStream stream = LsgoFunctionTest.class.getResourceAsStream("/de/evoal/benchmark/lsgo/reference-values.csv")) {
            Assertions.assertNotNull(stream, "reference-values.csv is missing");

            final BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.US_ASCII));
            reader.readLine();
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                final String[] values = line.split(",");
                result.add(new Reference(Integer.parseInt(values[0]), values[1], Double.parseDouble(values[2])));
            }
        }

        return result;
    }

    /**
     * @return the point as reference-values.cpp computes it.
     */
    private static double[] point(final LsgoFunction function, final String name) {
        final int dimension = function.dimension();
        final double[] x = new double[dimension];

        if (name.equals("zero")) {
            return x;
        }

        if (name.equals("optimum")) {
            final double[] shift = LsgoData.read(function.number()).shift();
            for (int i = 0; i < dimension; i++) {
                x[i] = function.number() == 12 ? shift[i] + 1.0 : shift[i];
            }
            return x;
        }

        final int k = Integer.parseInt(name.substring("grid-".length()));
        final double lb = function.lowerBound();
        final double ub = function.upperBound();
        for (int i = 0; i < dimension; i++) {
            x[i] = lb + (ub - lb) * ((7919L * i + 104729L * k) % 1000) / 999.0;
        }
        return x;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("references")
    public void valueAgreesWithTheOfficialCode(final Reference reference) {
        final LsgoFunction function = LsgoFunction.of(reference.function());
        final double actual = function.value(point(function, reference.point()));

        final double tolerance = Math.max(ABSOLUTE_TOLERANCE, RELATIVE_TOLERANCE * Math.abs(reference.value()));
        Assertions.assertEquals(reference.value(), actual, tolerance);
    }

    @Test
    public void everyFunctionHasReferenceValues() throws IOException {
        final List<Reference> references = references();
        for (int number = 1; number <= LsgoFunction.FUNCTION_COUNT; number++) {
            final int function = number;
            final long points = references.stream().filter(r -> r.function() == function).count();

            // f14 has no optimum point
            Assertions.assertEquals(number == 14 ? 4 : 5, points, "reference values of f" + number);
        }
    }

    static Stream<Integer> functions() {
        return Stream.iterate(1, n -> n <= LsgoFunction.FUNCTION_COUNT, n -> n + 1);
    }

    @ParameterizedTest(name = "f{0}")
    @MethodSource("functions")
    public void valueDoesNotChangeTheVariables(final int number) {
        final LsgoFunction function = LsgoFunction.of(number);
        final double[] x = point(function, "grid-1");
        final double[] copy = x.clone();

        function.value(x);

        Assertions.assertArrayEquals(copy, x);
    }

    @Test
    public void dimensionsAndBoundsFollowTheTechnicalReport() {
        for (int number = 1; number <= LsgoFunction.FUNCTION_COUNT; number++) {
            final LsgoFunction function = LsgoFunction.of(number);
            final double bound = switch (number) {
                case 2, 5, 9 -> 5;
                case 3, 6, 10 -> 32;
                default -> 100;
            };

            Assertions.assertEquals(number == 13 || number == 14 ? 905 : 1000, function.dimension(), "dimension of f" + number);
            Assertions.assertEquals(-bound, function.lowerBound(), "lower bound of f" + number);
            Assertions.assertEquals(bound, function.upperBound(), "upper bound of f" + number);
        }
    }

    @Test
    public void subcomponentsCoverTheVariables() {
        for (final int number : new int[] {4, 5, 6, 7, 8, 9, 10, 11, 13, 14}) {
            final LsgoData data = LsgoData.read(number);
            final int dimension = LsgoFunction.of(number).dimension();
            final int covered = Arrays.stream(data.sizes()).sum() - (data.sizes().length - 1) * data.overlap();

            // f4 to f7 have remaining variables after the subcomponents
            if (number <= 7) {
                Assertions.assertTrue(covered < dimension, "f" + number + " has remaining variables");
            } else {
                Assertions.assertEquals(dimension, covered, "subcomponents of f" + number);
            }

            final int[] permutation = data.permutation().clone();
            Arrays.sort(permutation);
            for (int i = 0; i < dimension; i++) {
                Assertions.assertEquals(i, permutation[i], "permutation of f" + number);
            }
        }
    }

    @Test
    public void subcomponentsFollowTheStructureOfTheFunctions() {
        for (final int number : new int[] {1, 2, 3, 12, 15}) {
            Assertions.assertEquals(List.of(), LsgoFunction.of(number).subcomponents(), "subcomponents of f" + number);
        }

        for (int number = 4; number <= 14; number++) {
            if (number == 12) {
                continue;
            }

            final LsgoFunction function = LsgoFunction.of(number);
            final List<List<Integer>> subcomponents = function.subcomponents();
            final int[] sizes = LsgoData.read(number).sizes();

            Assertions.assertEquals(number <= 7 ? 7 : 20, subcomponents.size(), "subcomponents of f" + number);
            for (int i = 0; i < subcomponents.size(); i++) {
                Assertions.assertEquals(sizes[i], subcomponents.get(i).size(), "size of subcomponent " + i + " of f" + number);
            }

            final long distinct = subcomponents.stream().flatMap(List::stream).distinct().count();
            if (number <= 7) {
                // the remaining variables are separable
                Assertions.assertEquals(Arrays.stream(sizes).sum(), distinct, "variables of the subcomponents of f" + number);
            } else {
                Assertions.assertEquals(function.dimension(), distinct, "variables of the subcomponents of f" + number);
            }

            // in f13 and f14, neighbouring subcomponents share 5 variables, the others none
            for (int i = 0; i + 1 < subcomponents.size(); i++) {
                final List<Integer> shared = new ArrayList<>(subcomponents.get(i));
                shared.retainAll(subcomponents.get(i + 1));
                Assertions.assertEquals(number >= 13 ? 5 : 0, shared.size(), "shared variables of subcomponents " + i + " and " + (i + 1) + " of f" + number);
            }
        }
    }

    @Test
    public void wrongNumberOfVariablesIsRejected() {
        final LsgoFunction function = LsgoFunction.of(1);

        Assertions.assertThrows(IllegalArgumentException.class, () -> function.value(new double[999]));
    }

    @Test
    public void unknownFunctionIsRejected() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> LsgoFunction.of(0));
        Assertions.assertThrows(IllegalArgumentException.class, () -> LsgoFunction.of(16));
    }
}
