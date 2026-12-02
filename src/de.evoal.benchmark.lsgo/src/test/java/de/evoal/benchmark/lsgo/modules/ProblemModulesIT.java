package de.evoal.benchmark.lsgo.modules;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import de.evoal.benchmark.lsgo.functions.LsgoFunction;

/**
 * Runs EvoAl with the problem modules in the plugin's jar:
 * <ul>
 *   <li>every problem with random search: EvoAl resolves the imported modules from the jar, and
 *     the value of every candidate is the value of the function at its search features, taken
 *     as x_1 to x_D in the order of the problem.</li>
 *   <li>the examples in {@code src/main/examples} as regressions: their output must be the one in
 *     their {@code expected} folder ({@code -Devoal.regressions.update=true} rewrites it).</li>
 * </ul>
 */
public class ProblemModulesIT {
    private static Path work(final String name) throws IOException {
        final Path folder = Path.of(System.getProperty("evoal.work"), name);
        deleteRecursively(folder);
        Files.createDirectories(folder);
        return folder;
    }

    private static void deleteRecursively(final Path folder) throws IOException {
        if (Files.exists(folder)) {
            try (Stream<Path> paths = Files.walk(folder)) {
                for (final Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    static Stream<Integer> functions() {
        return Stream.iterate(1, n -> n <= LsgoFunction.FUNCTION_COUNT, n -> n + 1);
    }

    @ParameterizedTest(name = "f{0}")
    @MethodSource("functions")
    public void everyProblemRunsWithTheValuesOfTheFunction(final int number) throws Exception {
        final Path folder = work("random-search-f" + number);
        final String module = "de.evoal.benchmark.lsgo.f" + number;
        Files.writeString(folder.resolve("search.ol"), """
                import "definitions" from 'de.evoal.core.math';
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

                import "data" from '%1$s';

                import "optimisation" from '%1$s';

                module 'search' {
                    configure 'random-search' for %1$s.'lsgo-f%2$d' {
                        'samples-per-iteration' := 2;
                        'initialisation' := 'random-population' {};
                        'comparator' := 'numeric-comparator' {};
                        'optimisation-function' := 'problem-function' {};
                        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];

                        document := ['candidates-per-iteration' {}];
                    }
                }
                """.formatted(module, number), StandardCharsets.UTF_8);

        final Path output = EvoalRun.search(folder, "search.ol");

        final List<String> lines = Files.readAllLines(output.resolve("search/candidates-per-iteration.csv"), StandardCharsets.UTF_8);
        final LsgoFunction function = LsgoFunction.of(number);
        final String[] header = lines.get(0).split(",");
        Assertions.assertEquals(2 + function.dimension() + 1, header.length, "columns of f" + number);
        for (int i = 0; i < function.dimension(); i++) {
            Assertions.assertEquals("x:" + i, header[2 + i]);
        }
        Assertions.assertEquals("y:0", header[header.length - 1]);

        // 2 candidates in each of the iterations 0 and 1
        Assertions.assertEquals(1 + 4, lines.size(), "candidates of f" + number);
        for (final String line : lines.subList(1, lines.size())) {
            final double[] values = Arrays.stream(line.split(",")).mapToDouble(Double::parseDouble).toArray();
            final double[] x = Arrays.copyOfRange(values, 2, 2 + function.dimension());
            for (final double value : x) {
                Assertions.assertTrue(function.lowerBound() <= value && value <= function.upperBound(), "candidate within the bounds");
            }
            Assertions.assertEquals(function.value(x), values[values.length - 1], "value of f" + number);
        }
    }

    static Stream<String> regressions() throws IOException {
        try (Stream<Path> folders = Files.list(Path.of(System.getProperty("evoal.regressions")))) {
            return folders.filter(Files::isDirectory).map(folder -> folder.getFileName().toString()).sorted().toList().stream();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("regressions")
    public void regressionGivesTheExpectedOutput(final String name) throws Exception {
        final Path source = Path.of(System.getProperty("evoal.regressions"), name);
        final Path folder = work("regression-" + name);
        try (Stream<Path> files = Files.list(source)) {
            for (final Path file : files.filter(Files::isRegularFile).toList()) {
                Files.copy(file, folder.resolve(file.getFileName()));
            }
        }

        final Path output = EvoalRun.search(folder, "search.ol");
        final Path expected = source.resolve("expected");

        if (Boolean.getBoolean("evoal.regressions.update")) {
            deleteRecursively(expected);
            copyRecursively(output, expected);
            return;
        }

        final List<Path> expectedFiles = files(expected);
        Assertions.assertEquals(expectedFiles, files(output), "output files of " + name);
        for (final Path file : expectedFiles) {
            Assertions.assertEquals(Files.readString(expected.resolve(file)), Files.readString(output.resolve(file)), file + " of " + name);
        }
    }

    @Test
    public void thereAreRegressions() throws IOException {
        Assertions.assertFalse(regressions().toList().isEmpty());
    }

    /**
     * The name of the folders with the provenance of a run (environment, hashes, configuration
     * copies), which are neither compared nor written as references: they change with every
     * build and every execution.
     */
    private static final String PROVENANCE = "provenance";

    /**
     * @return the files below the folder, relative to it, sorted, without those in a
     *   {@value #PROVENANCE} folder.
     */
    private static List<Path> files(final Path folder) throws IOException {
        try (Stream<Path> paths = Files.walk(folder)) {
            return paths.filter(Files::isRegularFile).map(folder::relativize).filter(file -> !isProvenance(file)).sorted().toList();
        }
    }

    /**
     * @return {@code true} if one of the folders of the relative path is {@value #PROVENANCE}.
     */
    private static boolean isProvenance(final Path file) {
        for (int i = 0; i < file.getNameCount() - 1; i++) {
            if (PROVENANCE.equals(file.getName(i).toString())) {
                return true;
            }
        }
        return false;
    }

    private static void copyRecursively(final Path from, final Path to) throws IOException {
        for (final Path file : files(from)) {
            Files.createDirectories(to.resolve(file).getParent());
            Files.copy(from.resolve(file), to.resolve(file));
        }
    }
}
