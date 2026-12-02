package de.evoal.benchmark.coco.main;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Runs the COCO experiment with the problem modules of two dimensions and checks COCO's data:
 *   one result folder with the data of every function, dimension and instance, and as many
 *   evaluations per problem as the budget of the configuration. The folder is
 *   {@code target/evoal-runs/coco-experiment/exdata/evoal-test}, and cocopp reads it (see the README).
 */
public class CocoExperimentIT {
    /**
     * The budget multiplier of the configurations (evaluations = multiplier × dimension).
     */
    private static final int BUDGET_MULTIPLIER = 10;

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

    private static String configuration(final int dimension) {
        final StringBuilder features = new StringBuilder();
        for (int i = 0; i < dimension; i++) {
            features.append(i == 0 ? "" : ", ").append("data 'x:").append(i).append("'");
        }

        return """
                import "definitions" from 'de.evoal.core.math';
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

                import "data" from 'de.evoal.benchmark.coco.bbob.d%1$d';

                import "optimisation" from 'de.evoal.benchmark.coco.bbob.d%1$d';

                module 'd%1$d' {
                    configure 'random-search' for de.evoal.benchmark.coco.bbob.d%1$d.'bbob-d%1$d' {
                        'samples-per-iteration' := 5;
                        'initialisation' := 'random-population' {};
                        'comparator' := 'numeric-comparator' {};
                        'optimisation-function' := 'problem-function' {};
                        'stopping-criteria' := [
                            'evaluation-budget' { 'maximum-evaluations' := %2$d; 'exhaustion' := 'budget-exhaustion.cut-off'; },
                            'iteration-count' { 'maximum-iterations' := 1000; }
                        ];
                    }
                }
                """.formatted(dimension, BUDGET_MULTIPLIER * dimension);
    }

    @Test
    public void experimentWritesTheDataOfEveryProblem() throws Exception {
        final Path folder = work("coco-experiment");
        Files.writeString(folder.resolve("d2.ol"), configuration(2), StandardCharsets.UTF_8);
        Files.writeString(folder.resolve("d3.ol"), configuration(3), StandardCharsets.UTF_8);

        final int exitCode = EvoalRun.run(folder,
                "-Bcore:main=coco-experiment",
                "-Boptimisation:evaluation-output-folder=" + EvoalRun.OUTPUT_FOLDER,
                "-Bcoco:configurations=d2.ol,d3.ol",
                "-Bcoco:result-folder=evoal-test",
                "-Bcoco:algorithm-info=random search, integration test",
                "-Bcoco:suite-instance=instances: 1-2",
                "-Bcoco:suite-options=function_indices: 1-2");
        Assertions.assertEquals(0, exitCode, EvoalRun.logEnd(folder));

        final Path data = folder.resolve("exdata/evoal-test");
        Assertions.assertTrue(Files.isDirectory(data), "COCO's result folder " + data);

        for (final int function : List.of(1, 2)) {
            // COCO numbers the info files of a function: bbobexp_f<function>_i<n>.info
            final List<Path> infos;
            try (Stream<Path> files = Files.list(data)) {
                infos = files.filter(file -> file.getFileName().toString().matches("bbobexp_f" + function + "_i\\d+\\.info")).toList();
            }
            Assertions.assertEquals(1, infos.size(), "info file of f" + function + " in " + data);
            final String text = Files.readString(infos.getFirst(), StandardCharsets.UTF_8);

            for (final int dimension : List.of(2, 3)) {
                Assertions.assertTrue(text.contains("DIM = " + dimension), "f" + function + " in dimension " + dimension + ":\n" + text);
            }

            // one entry 'instance:evaluations|...' per instance and dimension, with the budget as evaluations
            final List<Integer> evaluations = new ArrayList<>();
            final Matcher matcher = Pattern.compile("\\b\\d+:(\\d+)\\|").matcher(text);
            while (matcher.find()) {
                evaluations.add(Integer.parseInt(matcher.group(1)));
            }
            Assertions.assertEquals(List.of(2 * BUDGET_MULTIPLIER, 2 * BUDGET_MULTIPLIER, 3 * BUDGET_MULTIPLIER, 3 * BUDGET_MULTIPLIER),
                                    evaluations, "evaluations of f" + function + ":\n" + text);
        }
    }

    @Test
    public void unknownSuiteFailsWithAMessage() throws Exception {
        final Path folder = work("coco-experiment-unknown-suite");
        Files.writeString(folder.resolve("d2.ol"), configuration(2), StandardCharsets.UTF_8);

        final int exitCode = EvoalRun.run(folder,
                "-Bcore:main=coco-experiment",
                "-Boptimisation:evaluation-output-folder=" + EvoalRun.OUTPUT_FOLDER,
                "-Bcoco:configurations=d2.ol",
                "-Bcoco:suite=BBOB");

        // COCO itself would end the process with "COCO FATAL ERROR" and without EvoAl's log
        final String log = Files.readString(EvoalRun.log(folder), StandardCharsets.UTF_8);
        Assertions.assertNotEquals(0, exitCode, "EvoAl must fail");
        Assertions.assertTrue(log.contains("The COCO suite 'BBOB' (coco:suite) is not supported"), EvoalRun.logEnd(folder));
        Assertions.assertFalse(log.contains("COCO FATAL ERROR"), EvoalRun.logEnd(folder));
        Assertions.assertFalse(Files.exists(folder.resolve("exdata")), "no COCO data");
    }

    /**
     * Inputs that pass COCO's own checks but end the process later: COCO finds the key
     *   'base_evaluation_triggers' in the result folder and crashes on the value it reads there,
     *   and the suite options '5' turn the dimension 2 into 25.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "-Bcoco:result-folder=base_evaluation_triggers | coco:result-folder",
            "-Bcoco:suite-options=5                        | coco:suite-options"})
    public void inputThatCocoMisreadsFailsWithAMessage(final String argument, final String parameter) throws Exception {
        final String name = parameter.substring(parameter.indexOf(':') + 1);
        final Path folder = work("coco-experiment-misread-" + name);
        Files.writeString(folder.resolve("d2.ol"), configuration(2), StandardCharsets.UTF_8);

        final int exitCode = EvoalRun.run(folder,
                "-Bcore:main=coco-experiment",
                "-Boptimisation:evaluation-output-folder=" + EvoalRun.OUTPUT_FOLDER,
                "-Bcoco:configurations=d2.ol",
                argument);

        final String log = Files.readString(EvoalRun.log(folder), StandardCharsets.UTF_8);
        Assertions.assertNotEquals(0, exitCode, "EvoAl must fail");
        Assertions.assertTrue(log.contains("(" + parameter + ")"), EvoalRun.logEnd(folder));
        Assertions.assertFalse(log.contains("COCO FATAL ERROR"), EvoalRun.logEnd(folder));
        Assertions.assertFalse(Files.exists(folder.resolve("exdata")), "no COCO data");
    }

    @Test
    public void configurationWithoutExperimentProblemIsReported() throws Exception {
        final Path folder = work("coco-experiment-without-experiment-problem");
        Files.writeString(folder.resolve("d2.ol"), """
                import "definitions" from 'de.evoal.core.math';
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.benchmark.coco.optimisation';
                import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

                import "data" from 'de.evoal.benchmark.coco.bbob.d2';

                module 'd2' {
                    specify problem 'bbob' {
                        search for data 'x:0', data 'x:1'

                        map with 'coco-function' {
                            function := 1;
                            'instance' := 1;
                        }

                        and minimise data 'y:0'
                    }

                    configure 'random-search' for 'bbob' {
                        'samples-per-iteration' := 3;
                        'initialisation' := 'random-population' {};
                        'comparator' := 'numeric-comparator' {};
                        'optimisation-function' := 'problem-function' {};
                        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
                    }
                }
                """, StandardCharsets.UTF_8);

        final int exitCode = EvoalRun.run(folder,
                "-Bcore:main=coco-experiment",
                "-Boptimisation:evaluation-output-folder=" + EvoalRun.OUTPUT_FOLDER,
                "-Bcoco:configurations=d2.ol",
                "-Bcoco:suite-options=function_indices: 1-2 instance_indices: 1");
        Assertions.assertEquals(0, exitCode, EvoalRun.logEnd(folder));

        // one warning for the configuration, not one per problem
        final List<String> warnings = Files.readAllLines(EvoalRun.log(folder), StandardCharsets.UTF_8).stream()
                .filter(line -> line.contains("does not evaluate 'coco-experiment-problem'"))
                .toList();
        Assertions.assertEquals(1, warnings.size(), EvoalRun.logEnd(folder));
        Assertions.assertTrue(warnings.getFirst().contains("2 problems"), warnings.getFirst());
    }
}
