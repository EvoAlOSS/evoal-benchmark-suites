package de.evoal.benchmark.coco.main;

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
import org.junit.jupiter.params.provider.CsvSource;

import de.evoal.benchmark.coco.binding.Problem;
import de.evoal.benchmark.coco.binding.Suite;

/**
 * Runs EvoAl with the plugin: random search on BBOB problems with 'coco-function', whose values must
 *   be those of COCO at the candidates (computed here through the binding), and
 *   'coco-experiment-problem' outside the experiment, which must fail with a clear message.
 */
public class CocoFunctionIT {
    private static int occurrences(final String text, final String part) {
        int count = 0;
        for(int index = text.indexOf(part); index >= 0; index = text.indexOf(part, index + part.length())) {
            count++;
        }
        return count;
    }

    private static Path work(final String name) throws IOException {
        final String workFolder = System.getProperty("evoal.work");
        final Path folder = Path.of(workFolder, name);
        if(Files.exists(folder)) {
            try(Stream<Path> paths = Files.walk(folder)) {
                for(final Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
        Files.createDirectories(folder);

        return folder;
    }

    /**
     * Writes the configuration as {@code search.ol} into the folder.
     */
    private static void writeSearch(final Path folder, final String configuration) throws IOException {
        final Path file = folder.resolve("search.ol");
        Files.writeString(file, configuration, StandardCharsets.UTF_8);
    }

    @Nested
    @DisplayName("given a search with 'coco-function'")
    class SearchWithCocoFunction {
        @Test
        public void dimensionThatBbobDoesNotHaveFailsWithAMessage() throws Exception {
            // given
            final Path folder = work("coco-function-d4");
            writeSearch(folder, """
                    import "definitions" from 'de.evoal.core.math';
                    import "definitions" from 'de.evoal.optimisation.core';
                    import "definitions" from 'de.evoal.benchmark.coco.optimisation';
                    import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

                    import "data" from 'de.evoal.benchmark.coco.bbob.d5';

                    module 'search' {
                        specify problem 'bbob' {
                            search for data 'x:0', data 'x:1', data 'x:2', data 'x:3'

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
                    """);

            // when
            final int exitCode = EvoalRun.run(folder,
                    "-Bcore:main=heuristic-search",
                    "-Boptimisation:evaluation-output-folder=" + EvoalRun.OUTPUT_FOLDER,
                    "-Boptimisation:optimisation-configuration-file=search.ol");

            // then: COCO itself would fail with its own message, which does not name EvoAl's parameter
            final Path logFile = EvoalRun.log(folder);
            final String log = Files.readString(logFile, StandardCharsets.UTF_8);
            Assertions.assertNotEquals(0, exitCode, "EvoAl must fail");
            Assertions.assertTrue(log.contains("has no dimension 4"), EvoalRun.logEnd(folder));
            Assertions.assertFalse(log.contains("COCO FATAL ERROR"), EvoalRun.logEnd(folder));
        }

        @Test
        public void everyRunFreesItsProblemAndTheNextRunCreatesItsOwn() throws Exception {
            // given
            final Path folder = work("coco-function-runs");
            writeSearch(folder, """
                    import "definitions" from 'de.evoal.core.math';
                    import "definitions" from 'de.evoal.optimisation.core';
                    import "definitions" from 'de.evoal.benchmark.coco.optimisation';
                    import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

                    import "data" from 'de.evoal.benchmark.coco.bbob.d2';

                    module 'search' {
                        specify problem 'bbob' {
                            search for data 'x:0', data 'x:1'

                            map with 'coco-function' {
                                function := 3;
                                'instance' := 1;
                            }

                            and minimise data 'y:0'
                        }

                        configure 'random-search' for 'bbob' {
                            'samples-per-iteration' := 3;
                            'initialisation' := 'random-population' {};
                            'comparator' := 'numeric-comparator' {};
                            'optimisation-function' := 'problem-function' {};
                            'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 2; } ];
                        }
                    }
                    """);

            // when
            final int exitCode = EvoalRun.run(folder,
                    "-Bcore:main=heuristic-search-evaluation",
                    "-Bcore:logging=INFO",
                    "-Boptimisation:evaluation-output-folder=" + EvoalRun.OUTPUT_FOLDER,
                    "-Boptimisation:evaluation-iterations=3",
                    "-Boptimisation:optimisation-configuration-file=search.ol");

            // then
            Assertions.assertEquals(0, exitCode, EvoalRun.logEnd(folder));

            // every run creates the function with its suite and problem and frees both at its end
            final Path logFile = EvoalRun.log(folder);
            final String log = Files.readString(logFile, StandardCharsets.UTF_8);
            Assertions.assertEquals(3, occurrences(log, "Using COCO problem bbob_f003_i01_d02"),
                                    EvoalRun.logEnd(folder));
            Assertions.assertEquals(3, occurrences(log, "Freeing 2 COCO objects at the end of the run."),
                                    EvoalRun.logEnd(folder));
        }

        @ParameterizedTest(name = "function := {0}")
        @CsvSource({"25, 'is 25, but must be <='", "0, 'is 0, but must be >='"})
        public void functionOutsideBbobFailsInTheValidation(final int function, final String violation)
                throws Exception {
            // given
            final Path folder = work("coco-function-f" + function);
            writeSearch(folder, """
                    import "definitions" from 'de.evoal.core.math';
                    import "definitions" from 'de.evoal.optimisation.core';
                    import "definitions" from 'de.evoal.benchmark.coco.optimisation';
                    import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

                    import "data" from 'de.evoal.benchmark.coco.bbob.d2';

                    module 'search' {
                        specify problem 'bbob' {
                            search for data 'x:0', data 'x:1'

                            map with 'coco-function' {
                                function := %d;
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
                    """.formatted(function));

            // when
            final int exitCode = EvoalRun.run(folder,
                    "-Bcore:main=heuristic-search",
                    "-Boptimisation:evaluation-output-folder=" + EvoalRun.OUTPUT_FOLDER,
                    "-Boptimisation:optimisation-configuration-file=search.ol");

            // then: the validation of the configuration rejects it (exit code 3), before COCO gets it
            final Path logFile = EvoalRun.log(folder);
            final String log = Files.readString(logFile, StandardCharsets.UTF_8);
            Assertions.assertEquals(3, exitCode, EvoalRun.logEnd(folder));
            Assertions.assertTrue(log.contains(violation), EvoalRun.logEnd(folder));
            Assertions.assertFalse(log.contains("BBOB has the functions"), EvoalRun.logEnd(folder));
        }

        @ParameterizedTest(name = "f{0} i{1} d{2}")
        @CsvSource({"1, 1, 2", "7, 3, 5", "24, 2, 10", "15, 6, 40"})
        public void searchGetsTheValuesOfCoco(final int function, final int instance, final int dimension)
                throws Exception {
            // given
            final Path folder = work("coco-function-f" + function + "-i" + instance + "-d" + dimension);
            final String data = "de.evoal.benchmark.coco.bbob.d" + dimension;
            final StringBuilder features = new StringBuilder();
            for(int i = 0; i < dimension; i++) {
                features.append(i == 0 ? "" : ", ").append("data 'x:").append(i).append("'");
            }

            final String configuration = """
                    import "definitions" from 'de.evoal.core.math';
                    import "definitions" from 'de.evoal.optimisation.core';
                    import "definitions" from 'de.evoal.benchmark.coco.optimisation';
                    import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

                    import "data" from '%1$s';

                    module 'search' {
                        specify problem 'bbob' {
                            search for %2$s

                            map with 'coco-function' {
                                function := %3$d;
                                'instance' := %4$d;
                            }

                            and minimise data 'y:0'

                            document := ['candidates-per-iteration' {}];
                        }

                        configure 'random-search' for 'bbob' {
                            'samples-per-iteration' := 3;
                            'initialisation' := 'random-population' {};
                            'comparator' := 'numeric-comparator' {};
                            'optimisation-function' := 'problem-function' {};
                            'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
                        }
                    }
                    """.formatted(data, features, function, instance);
            writeSearch(folder, configuration);

            // when
            final Path output = EvoalRun.search(folder, "search.ol");

            // then
            final Path candidates = output.resolve("search/candidates-per-iteration.csv");
            final List<String> lines = Files.readAllLines(candidates, StandardCharsets.UTF_8);
            Assertions.assertEquals(1 + 6, lines.size(), "3 candidates in each of the iterations 0 and 1");

            try(Suite suite = new Suite("bbob", "instances: " + instance, "");
                Problem problem = suite.getProblemByFuncDimInst(function, dimension, instance)) {
                final int numberOfLines = lines.size();
                for(final String line : lines.subList(1, numberOfLines)) {
                    final String[] fields = line.split(",");
                    final double[] values = Arrays.stream(fields).mapToDouble(Double::parseDouble).toArray();
                    final double[] x = Arrays.copyOfRange(values, 2, 2 + dimension);
                    for(final double value : x) {
                        Assertions.assertTrue(-5 <= value && value <= 5, "candidate within the bounds");
                    }
                    Assertions.assertEquals(problem.evaluateFunction(x)[0], values[values.length - 1],
                                            "value of " + problem.getId());
                }
            }
        }
    }

    @Nested
    @DisplayName("given the problem module of a dimension outside a COCO experiment")
    class ProblemModuleOutsideTheExperiment {
        @Test
        public void experimentProblemFailsOutsideTheExperiment() throws Exception {
            // given
            final Path folder = work("experiment-problem-outside");
            writeSearch(folder, """
                    import "definitions" from 'de.evoal.core.math';
                    import "definitions" from 'de.evoal.optimisation.core';
                    import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

                    import "data" from 'de.evoal.benchmark.coco.bbob.d2';

                    import "optimisation" from 'de.evoal.benchmark.coco.bbob.d2';

                    module 'search' {
                        configure 'random-search' for de.evoal.benchmark.coco.bbob.d2.'bbob-d2' {
                            'samples-per-iteration' := 3;
                            'initialisation' := 'random-population' {};
                            'comparator' := 'numeric-comparator' {};
                            'optimisation-function' := 'problem-function' {};
                            'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
                        }
                    }
                    """);

            // when
            final int exitCode = EvoalRun.run(folder,
                    "-Bcore:main=heuristic-search",
                    "-Boptimisation:evaluation-output-folder=" + EvoalRun.OUTPUT_FOLDER,
                    "-Boptimisation:optimisation-configuration-file=search.ol");

            // then
            final Path logFile = EvoalRun.log(folder);
            final String log = Files.readString(logFile, StandardCharsets.UTF_8);
            Assertions.assertNotEquals(0, exitCode, "EvoAl must fail");
            Assertions.assertTrue(log.contains("'coco-experiment-problem' evaluates the problem of a COCO experiment"),
                                  EvoalRun.logEnd(folder));
        }
    }
}
