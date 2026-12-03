package de.evoal.benchmark.coco.main;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Runs the COCO experiment in a German locale ({@value #LOCALE}) and checks that COCO's data hold
 *   decimal points: COCO formats numbers with the C library, whose locale the JVM takes from the
 *   environment, so without the binding's {@code setlocale(LC_NUMERIC, "C")} the files would hold
 *   decimal commas, which cocopp cannot read.
 * <p>
 * The test needs the locale. Without it, the test skips, or fails if the system property
 *   {@value #REQUIRED_PROPERTY} is {@code true} (the pipeline sets it and installs the locale), so it
 *   cannot pass without testing anything.
 */
public class CocoExperimentLocaleIT {
    private static final String CONFIGURATION = """
            import "definitions" from 'de.evoal.core.math';
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

            import "data" from 'de.evoal.benchmark.coco.bbob.d2';

            import "optimisation" from 'de.evoal.benchmark.coco.bbob.d2';

            module 'd2' {
                configure 'random-search' for de.evoal.benchmark.coco.bbob.d2.'bbob-d2' {
                    'samples-per-iteration' := 5;
                    'initialisation' := 'random-population' {};
                    'comparator' := 'numeric-comparator' {};
                    'optimisation-function' := 'problem-function' {};
                    'stopping-criteria' := [
                        'evaluation-budget' {
                            'maximum-evaluations' := 20;
                            'exhaustion' := 'budget-exhaustion.cut-off';
                        },
                        'iteration-count' { 'maximum-iterations' := 1000; }
                    ];
                }
            }
            """;

    private static final Pattern DECIMAL_COMMA = Pattern.compile("\\d,\\d");

    private static final Pattern DECIMAL_POINT = Pattern.compile("\\d\\.\\d");

    private static final String LOCALE = "de_DE.UTF-8";

    /**
     * The system property that makes the locale required.
     */
    private static final String REQUIRED_PROPERTY = "evoal.coco.locale.required";

    /**
     * Skips or fails the test if the locale is not installed ({@code locale -a} lists it as
     *   {@code de_DE.UTF-8} on macOS and {@code de_DE.utf8} on Linux).
     */
    private static void requireLocale() throws IOException, InterruptedException {
        final Process process = new ProcessBuilder("locale", "-a").redirectErrorStream(true).start();
        final byte[] bytes = process.getInputStream().readAllBytes();
        final String locales = new String(bytes, StandardCharsets.UTF_8);
        process.waitFor();
        final boolean installed = locales.lines()
                                         .map(name -> name.trim().toLowerCase(Locale.ROOT).replace("-", ""))
                                         .anyMatch("de_de.utf8"::equals);

        final String message = "the locale " + LOCALE + " is not installed (locale -a)";
        if(!installed && Boolean.getBoolean(REQUIRED_PROPERTY)) {
            Assertions.fail(message + " (system property " + REQUIRED_PROPERTY + ")");
        }
        Assumptions.assumeTrue(installed, message);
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

    @Nested
    @DisplayName("given the German locale " + LOCALE)
    class GermanLocale {
        @Test
        public void dataHaveDecimalPointsInAGermanLocale() throws Exception {
            // given
            requireLocale();
            final Path folder = work("coco-experiment-locale");
            final Path configurationFile = folder.resolve("d2.ol");
            Files.writeString(configurationFile, CONFIGURATION, StandardCharsets.UTF_8);
            final Map<String, String> germanLocale = Map.of("LC_ALL", LOCALE, "LANG", LOCALE);

            // when
            final int exitCode = EvoalRun.run(folder,
                    germanLocale,
                    "-Bcore:main=coco-experiment",
                    "-Boptimisation:evaluation-output-folder=" + EvoalRun.OUTPUT_FOLDER,
                    "-Bcoco:configurations=d2.ol",
                    "-Bcoco:result-folder=locale-test",
                    "-Bcoco:suite-instance=instances: 1",
                    "-Bcoco:suite-options=function_indices: 1-2");

            // then
            Assertions.assertEquals(0, exitCode, EvoalRun.logEnd(folder));

            final Path data = folder.resolve("exdata/locale-test");
            final List<Path> files;
            try(Stream<Path> paths = Files.walk(data)) {
                files = paths.filter(Files::isRegularFile)
                             .filter(file -> file.toString().endsWith(".info") || file.toString().endsWith(".dat"))
                             .sorted()
                             .toList();
            }
            Assertions.assertFalse(files.isEmpty(), "COCO's .info and .dat files in " + data);

            boolean anyDecimalPoint = false;
            for(final Path file : files) {
                final String text = Files.readString(file, StandardCharsets.UTF_8);
                Assertions.assertFalse(DECIMAL_COMMA.matcher(text).find(), "decimal comma in " + file + ":\n" + text);
                anyDecimalPoint |= DECIMAL_POINT.matcher(text).find();
            }
            Assertions.assertTrue(anyDecimalPoint, "no number with a decimal point in " + files);
        }
    }
}
