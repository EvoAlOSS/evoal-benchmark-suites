package de.evoal.benchmark.coco.main;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Runs the configurations of the examples {@code coco-experiment} and {@code coco-cma-es}
 *   (src/main/examples) as their {@code 01-run-*.sh} scripts do, restricted to function 1 and
 *   instance 1, and checks that COCO writes the data of the problem in every dimension with the
 *   budget of the configuration.
 */
public class CocoExamplesIT {
    private static Path work(final String name) throws IOException {
        final Path folder = Path.of(System.getProperty("evoal.work"), name);
        if (Files.exists(folder)) {
            try (Stream<Path> paths = Files.walk(folder)) {
                for (final Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
        Files.createDirectories(folder);
        return folder;
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"random-search", "ea"})
    public void exampleWritesTheDataOfTheProblem(final String algorithm) throws Exception {
        final Path example = Path.of(System.getProperty("evoal.examples"), "coco-experiment");
        final Path folder = work("example-coco-experiment-" + algorithm);
        final List<String> configurations = List.of(algorithm + "-d2.ol", algorithm + "-d3.ol", algorithm + "-d5.ol");
        for (final String configuration : configurations) {
            Files.copy(example.resolve(configuration), folder.resolve(configuration));
        }

        final int exitCode = EvoalRun.run(folder,
                "-Bcore:main=coco-experiment",
                "-Boptimisation:evaluation-output-folder=" + EvoalRun.OUTPUT_FOLDER,
                "-Bcoco:configurations=" + String.join(",", configurations),
                "-Bcoco:result-folder=" + algorithm,
                "-Bcoco:algorithm-name=" + algorithm,
                "-Bcoco:suite-instance=instances: 1",
                "-Bcoco:suite-options=function_indices: 1");
        Assertions.assertEquals(0, exitCode, EvoalRun.logEnd(folder));

        final Path info = folder.resolve("exdata").resolve(algorithm).resolve("bbobexp_f1_i1.info");
        Assertions.assertTrue(Files.isRegularFile(info), "COCO's info file " + info);
        final String text = Files.readString(info, StandardCharsets.UTF_8);
        for (final int dimension : List.of(2, 3, 5)) {
            Assertions.assertTrue(text.contains("DIM = " + dimension), "f1 in dimension " + dimension + ":\n" + text);
            Assertions.assertTrue(text.contains("_DIM" + dimension + "_i1.dat, 1:" + (100 * dimension) + "|"),
                                  "budget of 100 × " + dimension + " evaluations:\n" + text);
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"cma-es-bipop", "cma-es-ipop", "sep-cma-es-ipop"})
    public void cmaEsExampleWritesTheDataOfTheProblem(final String variant) throws Exception {
        final Path example = Path.of(System.getProperty("evoal.examples"), "coco-cma-es");
        final Path folder = work("example-coco-cma-es-" + variant);
        final List<Integer> dimensions = List.of(2, 3, 5, 10);
        final List<String> configurations = dimensions.stream()
                                                      .map(dimension -> variant + "-d" + dimension + ".ol")
                                                      .toList();
        for (final String configuration : configurations) {
            Files.copy(example.resolve(configuration), folder.resolve(configuration));
        }

        final int exitCode = EvoalRun.run(folder,
                "-Bcore:main=coco-experiment",
                "-Boptimisation:evaluation-output-folder=" + EvoalRun.OUTPUT_FOLDER,
                "-Bcoco:configurations=" + String.join(",", configurations),
                "-Bcoco:result-folder=" + variant,
                "-Bcoco:algorithm-name=" + variant,
                "-Bcoco:suite-instance=instances: 1",
                "-Bcoco:suite-options=function_indices: 1");
        Assertions.assertEquals(0, exitCode, EvoalRun.logEnd(folder));

        final Path info = folder.resolve("exdata").resolve(variant).resolve("bbobexp_f1_i1.info");
        Assertions.assertTrue(Files.isRegularFile(info), "COCO's info file " + info);
        final String text = Files.readString(info, StandardCharsets.UTF_8);
        for (final int dimension : dimensions) {
            // the restarts may end before the budget, e.g. on the sphere function
            final Matcher matcher = Pattern.compile("_DIM" + dimension + "_i1\\.dat, 1:(\\d+)\\|").matcher(text);
            Assertions.assertTrue(matcher.find(), "f1 in dimension " + dimension + ":\n" + text);
            final long evaluations = Long.parseLong(matcher.group(1));
            Assertions.assertTrue(evaluations > 0 && evaluations <= 10000L * dimension,
                                  "at most 10^4 × " + dimension + " evaluations:\n" + text);
        }
    }
}
