package de.evoal.benchmark.lsgo.functions;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The official data of a CEC 2013 LSGO function, read from the resources
 *   {@code de/evoal/benchmark/lsgo/data/fNN/<variable>.txt} that
 *   {@code conversion/convert-lsgo-data.py} converts from the MATLAB files of the
 *   benchmark (one line per row, the values of a row separated by commas).
 *
 * @param lowerBound the lower bound of every variable ({@code lb})
 * @param upperBound the upper bound of every variable ({@code ub})
 * @param shift the shift vector, the optimum of most functions ({@code xopt})
 * @param permutation the order in which the subcomponents take the variables,
 *   0-based ({@code p}, stored 1-based), or {@code null}
 * @param sizes the sizes of the subcomponents ({@code s}), or {@code null}
 * @param weights the weights of the subcomponents ({@code w}), or {@code null}
 * @param rotation25 the rotation matrix of the subcomponents of size 25 ({@code R25}), or {@code null}
 * @param rotation50 the rotation matrix of the subcomponents of size 50 ({@code R50}), or {@code null}
 * @param rotation100 the rotation matrix of the subcomponents of size 100 ({@code R100}), or {@code null}
 * @param overlap the number of variables that neighbouring subcomponents share ({@code m}, f13 and f14), or 0
 */
record LsgoData(double lowerBound,
                double upperBound,
                double[] shift,
                int[] permutation,
                int[] sizes,
                double[] weights,
                double[][] rotation25,
                double[][] rotation50,
                double[][] rotation100,
                int overlap) {
    private static boolean exists(final String folder, final String variable) {
        return LsgoData.class.getResource(folder + variable + ".txt") != null;
    }

    /**
     * @return the 1-based indices of the variable as 0-based indices.
     */
    private static int[] indices(final String folder, final String variable) {
        final int[] result = integers(folder, variable);
        if(result != null) {
            for(int i = 0; i < result.length; i++) {
                result[i] -= 1;
            }
        }
        return result;
    }

    private static int[] integers(final String folder, final String variable) {
        final double[] values = vector(folder, variable);
        if(values == null) {
            return null;
        }

        final int[] result = new int[values.length];
        for(int i = 0; i < values.length; i++) {
            result[i] = (int) values[i];
            if(result[i] != values[i]) {
                throw new IllegalStateException(folder + variable + ".txt: " + values[i] + " is not an integer.");
            }
        }
        return result;
    }

    /**
     * @return the rows of the comma-separated file {@code <folder><variable>.txt}, or {@code null} if
     *   the function has no such file
     * @throws IllegalStateException if the file is a Git LFS pointer instead of the data
     */
    private static double[][] matrix(final String folder, final String variable) {
        final String name = folder + variable + ".txt";

        try(InputStream stream = LsgoData.class.getResourceAsStream(name)) {
            if(stream == null) {
                return null;
            }

            final List<double[]> rows = new ArrayList<>();
            final BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.US_ASCII));
            for(String line = reader.readLine(); line != null; line = reader.readLine()) {
                if(line.startsWith("version https://git-lfs")) {
                    // the data are stored with Git LFS, and without it, a checkout has the pointer files only
                    throw new IllegalStateException(name + " is a Git LFS pointer, not the data. Build the plugin "
                            + "from a checkout with Git LFS (git lfs install, git lfs pull).");
                }
                if(!line.isBlank()) {
                    final String[] values = line.split(",");
                    final double[] row = new double[values.length];
                    for(int i = 0; i < values.length; i++) {
                        row[i] = Double.parseDouble(values[i]);
                    }
                    rows.add(row);
                }
            }
            return rows.toArray(double[][]::new);
        } catch(final IOException e) {
            throw new UncheckedIOException("Cannot read " + name + ".", e);
        }
    }

    /**
     * Reads the data of function {@code number} (1 to 15).
     */
    static LsgoData read(final int number) {
        final String folder = String.format("/de/evoal/benchmark/lsgo/data/f%02d/", number);

        return new LsgoData(
                scalar(folder, "lb"),
                scalar(folder, "ub"),
                vector(folder, "xopt"),
                indices(folder, "p"),
                integers(folder, "s"),
                vector(folder, "w"),
                matrix(folder, "R25"),
                matrix(folder, "R50"),
                matrix(folder, "R100"),
                exists(folder, "m") ? (int) scalar(folder, "m") : 0);
    }

    /**
     * @return the rotation matrix of subcomponents of the given size.
     */
    double[][] rotation(final int size) {
        return switch(size) {
            case 25 -> rotation25;
            case 50 -> rotation50;
            case 100 -> rotation100;
            default -> throw new IllegalStateException("No rotation matrix for a subcomponent of size " + size + ".");
        };
    }

    private static double scalar(final String folder, final String variable) {
        return matrix(folder, variable)[0][0];
    }

    /**
     * @return all values of the variable row by row, or {@code null} if the function has no such variable.
     */
    private static double[] vector(final String folder, final String variable) {
        final double[][] rows = matrix(folder, variable);
        if(rows == null) {
            return null;
        }

        final List<Double> values = new ArrayList<>();
        for(final double[] row : rows) {
            for(final double value : row) {
                values.add(value);
            }
        }
        return values.stream().mapToDouble(Double::doubleValue).toArray();
    }
}
