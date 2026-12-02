package de.evoal.benchmark.lsgo.modules;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
     * Runs the configuration in the working folder and fails the test with the end of the log if
     *   EvoAl fails.
     *
     * @return the output folder of the run
     */
    static Path search(final Path workingFolder, final String configuration) throws IOException, InterruptedException {
        final String modulePath = System.getProperty("evoal.runtime") + File.pathSeparator
                                  + System.getProperty("evoal.plugin");
        final String java = ProcessHandle.current().info().command().orElse("java");

        final List<String> command = List.of(
                java,
                "-Dorg.jboss.logging.provider=slf4j",
                "-Dfile.encoding=UTF-8",
                "--module-path", modulePath,
                "--add-modules", "ALL-MODULE-PATH",
                "-m", "de.evoal.core.main/de.evoal.core.main.Evoal",
                "-Bcore:main=heuristic-search",
                "-Boptimisation:evaluation-output-folder=" + OUTPUT_FOLDER,
                "-Bcore:seed=" + SEED,
                "-Bcore:evaluation-threads=1",
                "-Bcore:logging=WARN",
                "-Boptimisation:optimisation-configuration-file=" + configuration);

        final Path log = workingFolder.resolve("run.log");
        final File directory = workingFolder.toFile();
        final File logFile = log.toFile();
        final Process process = new ProcessBuilder(command)
                .directory(directory)
                .redirectErrorStream(true)
                .redirectOutput(logFile)
                .start();

        if(!process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
            process.destroyForcibly();
            Assertions.fail("EvoAl did not finish within " + TIMEOUT_MINUTES + " minutes, see " + log);
        }
        if(process.exitValue() != 0) {
            final List<String> lines = Files.readAllLines(log, StandardCharsets.UTF_8);
            final int numberOfLines = lines.size();
            final int firstLine = Math.max(0, numberOfLines - 30);
            final List<String> lastLines = lines.subList(firstLine, numberOfLines);
            final String end = String.join("\n", lastLines);
            Assertions.fail("EvoAl failed with exit code " + process.exitValue() + ", see " + log + ":\n" + end);
        }

        return workingFolder.resolve(OUTPUT_FOLDER);
    }
}
