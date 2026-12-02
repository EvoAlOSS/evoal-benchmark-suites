package de.evoal.benchmark.coco.main;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Assertions;

/**
 * Runs a search with EvoAl as {@code bin/evoal-search.sh} of a release does, with the module path
 *   that the build assembles (system properties {@code evoal.runtime}: EvoAl and the plugins of the
 *   tests, {@code evoal.plugin}: this plugin), the seed 42 and one evaluation thread, so a run gives
 *   the same output on every machine.
 */
final class EvoalRun {
    /**
     * The output folder of a run, relative to its working folder.
     */
    static final String OUTPUT_FOLDER = "output";

    private static final String SEED = "42";

    private static final long TIMEOUT_MINUTES = 5;

    private EvoalRun() {
    }

    /**
     * @return the log of the run in the working folder.
     */
    static Path log(final Path workingFolder) {
        return workingFolder.resolve("run.log");
    }

    /**
     * @return the last 30 lines of the log.
     */
    static String logEnd(final Path workingFolder) throws IOException {
        final Path log = log(workingFolder);
        final List<String> lines = Files.readAllLines(log, StandardCharsets.UTF_8);
        final int numberOfLines = lines.size();
        final int firstLine = Math.max(0, numberOfLines - 30);
        final List<String> lastLines = lines.subList(firstLine, numberOfLines);

        return String.join("\n", lastLines);
    }

    /**
     * Runs EvoAl in the working folder with the seed, one evaluation thread and the given
     *   arguments (e.g. {@code -Bcore:main=...}). The output goes to {@link #log}.
     *
     * @return the exit code of EvoAl
     */
    static int run(final Path workingFolder, final String... arguments) throws IOException, InterruptedException {
        final Map<String, String> noFurtherVariables = Map.of();

        return run(workingFolder, noFurtherVariables, arguments);
    }

    /**
     * Runs EvoAl as {@link #run(Path, String...)} does, with further environment variables (e.g.
     *   {@code LC_ALL}).
     *
     * @return the exit code of EvoAl
     */
    static int run(final Path workingFolder, final Map<String, String> environment, final String... arguments)
            throws IOException, InterruptedException {
        final String modulePath = System.getProperty("evoal.runtime") + File.pathSeparator
                                  + System.getProperty("evoal.plugin");
        final String java = ProcessHandle.current().info().command().orElse("java");

        final List<String> command = new ArrayList<>();
        Collections.addAll(command,
                java,
                "-Dorg.jboss.logging.provider=slf4j",
                "-Dfile.encoding=UTF-8",
                // the COCO binding loads its native library (src/main/options/JVM_OPTS)
                "--enable-native-access=de.evoal.benchmark.coco.binding",
                "--module-path", modulePath,
                "--add-modules", "ALL-MODULE-PATH",
                "-m", "de.evoal.core.main/de.evoal.core.main.Evoal",
                "-Bcore:seed=" + SEED,
                "-Bcore:evaluation-threads=1",
                "-Bcore:logging=WARN");
        Collections.addAll(command, arguments);

        final File directory = workingFolder.toFile();
        final File logFile = log(workingFolder).toFile();
        final ProcessBuilder builder = new ProcessBuilder(command)
                .directory(directory)
                .redirectErrorStream(true)
                .redirectOutput(logFile);
        builder.environment().putAll(environment);
        final Process process = builder.start();

        if(!process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
            process.destroyForcibly();
            Assertions.fail("EvoAl did not finish within " + TIMEOUT_MINUTES + " minutes, see " + log(workingFolder));
        }
        return process.exitValue();
    }

    /**
     * Runs the configuration with {@code heuristic-search} in the working folder and fails the test
     *   with the end of the log if EvoAl fails.
     *
     * @return the output folder of the run
     */
    static Path search(final Path workingFolder, final String configuration) throws IOException, InterruptedException {
        final int exitCode = run(workingFolder,
                "-Bcore:main=heuristic-search",
                "-Boptimisation:evaluation-output-folder=" + OUTPUT_FOLDER,
                "-Boptimisation:optimisation-configuration-file=" + configuration);
        if(exitCode != 0) {
            Assertions.fail("EvoAl failed with exit code " + exitCode + ", see " + log(workingFolder) + ":\n"
                            + logEnd(workingFolder));
        }
        return workingFolder.resolve(OUTPUT_FOLDER);
    }
}
