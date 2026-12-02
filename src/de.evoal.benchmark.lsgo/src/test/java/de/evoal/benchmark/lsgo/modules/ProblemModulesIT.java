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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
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
    /**
     * The name of the folders with the provenance of a run (environment, hashes, configuration
     *   copies), which are neither compared nor written as references: they change with every
     *   build and every execution.
     */
    private static final String PROVENANCE = "provenance";

    private static void copyRecursively(final Path from, final Path to) throws IOException {
        for(final Path file : files(from)) {
            final Path source = from.resolve(file);
            final Path target = to.resolve(file);
            final Path targetFolder = target.getParent();
            Files.createDirectories(targetFolder);
            Files.copy(source, target);
        }
    }

    private static void deleteRecursively(final Path folder) throws IOException {
        if(Files.exists(folder)) {
            try(Stream<Path> paths = Files.walk(folder)) {
                for(final Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    /**
     * @return the files below the folder, relative to it, sorted, without those in a
     *   {@value #PROVENANCE} folder.
     */
    private static List<Path> files(final Path folder) throws IOException {
        try(Stream<Path> paths = Files.walk(folder)) {
            return paths.filter(Files::isRegularFile)
                        .map(folder::relativize)
                        .filter(file -> !isProvenance(file))
                        .sorted()
                        .toList();
        }
    }

    static Stream<Integer> functions() {
        return Stream.iterate(1, n -> n <= LsgoFunction.FUNCTION_COUNT, n -> n + 1);
    }

    /**
     * @return {@code true} if one of the folders of the relative path is {@value #PROVENANCE}.
     */
    private static boolean isProvenance(final Path file) {
        for(int i = 0; i < file.getNameCount() - 1; i++) {
            final String folderName = file.getName(i).toString();
            if(PROVENANCE.equals(folderName)) {
                return true;
            }
        }
        return false;
    }

    static Stream<String> regressions() throws IOException {
        final String regressionFolder = System.getProperty("evoal.regressions");
        final Path regressions = Path.of(regressionFolder);
        try(Stream<Path> folders = Files.list(regressions)) {
            return folders.filter(Files::isDirectory)
                          .map(folder -> folder.getFileName().toString())
                          .sorted()
                          .toList()
                          .stream();
        }
    }

    private static Path work(final String name) throws IOException {
        final String workFolder = System.getProperty("evoal.work");
        final Path folder = Path.of(workFolder, name);
        deleteRecursively(folder);
        Files.createDirectories(folder);

        return folder;
    }

    @Nested
    @DisplayName("given a random search on the problem module of an LSGO function")
    class RandomSearchOnAFunction {
        @ParameterizedTest(name = "f{0}")
        @MethodSource("de.evoal.benchmark.lsgo.modules.ProblemModulesIT#functions")
        public void everyProblemRunsWithTheValuesOfTheFunction(final int number) throws Exception {
            // given
            final Path folder = work("random-search-f" + number);
            final String module = "de.evoal.benchmark.lsgo.f" + number;
            final String configuration = """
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
                    """.formatted(module, number);
            final Path configurationFile = folder.resolve("search.ol");
            Files.writeString(configurationFile, configuration, StandardCharsets.UTF_8);

            // when
            final Path output = EvoalRun.search(folder, "search.ol");

            // then
            final Path candidates = output.resolve("search/candidates-per-iteration.csv");
            final List<String> lines = Files.readAllLines(candidates, StandardCharsets.UTF_8);
            final LsgoFunction function = LsgoFunction.of(number);
            final int dimension = function.dimension();
            final String[] header = lines.get(0).split(",");
            Assertions.assertEquals(2 + dimension + 1, header.length, "columns of f" + number);
            for(int i = 0; i < dimension; i++) {
                Assertions.assertEquals("x:" + i, header[2 + i]);
            }
            Assertions.assertEquals("y:0", header[header.length - 1]);

            // 2 candidates in each of the iterations 0 and 1
            Assertions.assertEquals(1 + 4, lines.size(), "candidates of f" + number);
            final int numberOfLines = lines.size();
            for(final String line : lines.subList(1, numberOfLines)) {
                final String[] fields = line.split(",");
                final double[] values = Arrays.stream(fields).mapToDouble(Double::parseDouble).toArray();
                final double[] x = Arrays.copyOfRange(values, 2, 2 + dimension);
                for(final double value : x) {
                    Assertions.assertTrue(function.lowerBound() <= value && value <= function.upperBound(),
                                          "candidate within the bounds");
                }
                Assertions.assertEquals(function.value(x), values[values.length - 1], "value of f" + number);
            }
        }
    }

    @Nested
    @DisplayName("given the regressions in src/main/examples")
    class Regressions {
        @ParameterizedTest(name = "{0}")
        @MethodSource("de.evoal.benchmark.lsgo.modules.ProblemModulesIT#regressions")
        public void regressionGivesTheExpectedOutput(final String name) throws Exception {
            // given
            final String regressionFolder = System.getProperty("evoal.regressions");
            final Path source = Path.of(regressionFolder, name);
            final Path folder = work("regression-" + name);
            try(Stream<Path> files = Files.list(source)) {
                for(final Path file : files.filter(Files::isRegularFile).toList()) {
                    final Path fileName = file.getFileName();
                    final Path target = folder.resolve(fileName);
                    Files.copy(file, target);
                }
            }

            // when
            final Path output = EvoalRun.search(folder, "search.ol");

            // then
            final Path expected = source.resolve("expected");
            if(Boolean.getBoolean("evoal.regressions.update")) {
                deleteRecursively(expected);
                copyRecursively(output, expected);
                return;
            }

            final List<Path> expectedFiles = files(expected);
            Assertions.assertEquals(expectedFiles, files(output), "output files of " + name);
            for(final Path file : expectedFiles) {
                Assertions.assertEquals(Files.readString(expected.resolve(file)),
                                        Files.readString(output.resolve(file)), file + " of " + name);
            }
        }

        @Test
        public void thereAreRegressions() throws IOException {
            // when
            final List<String> names = regressions().toList();

            // then
            Assertions.assertFalse(names.isEmpty());
        }
    }
}
