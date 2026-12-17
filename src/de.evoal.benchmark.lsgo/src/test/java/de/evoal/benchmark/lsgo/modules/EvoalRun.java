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
 * <p>
 * A run reads its configuration through {@code evoal-lang}, which EvoAl starts with Node.js. The module
 *   path has neither, so the environment variable {@code EVOAL_LANG_HOME} must name a folder with
 *   {@code node/} and {@code language-server/} (see the README of the repository). The run inherits
 *   the environment of Maven. Before EvoAl starts, the test fails if the variable is not set or its
 *   folder lacks Node.js ({@code node/bin/node}) or {@code evoal-lang}
 *   ({@code language-server/evoal-lang.cjs}). A relative folder is resolved against the folder in which
 *   Maven was started, and the run gets the absolute folder, as EvoAl would resolve it against the
 *   working folder of the run.
 */
final class EvoalRun {
    /**
     * The environment variable with the folder of Node.js and {@code evoal-lang}.
     */
    private static final String EVOAL_LANG_HOME_VARIABLE = "EVOAL_LANG_HOME";

    /**
     * The output folder of a run, relative to its working folder.
     */
    static final String OUTPUT_FOLDER = "output";

    private static final String SEED = "42";

    private static final long TIMEOUT_MINUTES = 5;

    private EvoalRun() {
    }

    /**
     * Checks {@value #EVOAL_LANG_HOME_VARIABLE} before a run, so that a build without Node.js or
     *   {@code evoal-lang} fails with one message instead of a log of EvoAl per run. A relative folder is
     *   resolved against the folder in which Maven was started (system property
     *   {@code evoal.start.folder}), otherwise against the working folder of the tests.
     *
     * @return the absolute folder of {@value #EVOAL_LANG_HOME_VARIABLE}
     */
    private static Path evoalLangHome() {
        final String value = System.getenv(EVOAL_LANG_HOME_VARIABLE);
        if(value == null || value.isBlank()) {
            return Assertions.fail("The environment variable " + EVOAL_LANG_HOME_VARIABLE + " is not set, but "
                                   + "EvoAl needs it for its runs: a folder with Node.js (node/bin/node) and "
                                   + "evoal-lang (language-server/evoal-lang.cjs), see the README of the repository");
        }

        final String testWorkingFolder = System.getProperty("user.dir");
        final String startFolder = System.getProperty("evoal.start.folder", testWorkingFolder);
        final Path home = Path.of(startFolder).resolve(value).toAbsolutePath().normalize();
        // as EvoAl's EvoalLang: node.exe on Windows
        final Path node = home.resolve("node").resolve("bin").resolve("node");
        final Path windowsNode = node.resolveSibling("node.exe");
        final Path evoalLang = home.resolve("language-server").resolve("evoal-lang.cjs");
        final boolean hasNode = Files.isRegularFile(node) || Files.isRegularFile(windowsNode);
        final boolean hasEvoalLang = Files.isRegularFile(evoalLang);
        if(!hasNode || !hasEvoalLang) {
            return Assertions.fail("The folder " + home + " of the environment variable " + EVOAL_LANG_HOME_VARIABLE
                                   + " lacks Node.js (node/bin/node) or evoal-lang (language-server/evoal-lang.cjs), "
                                   + "but EvoAl needs both for its runs, see the README of the repository");
        }

        return home;
    }

    /**
     * Runs the configuration in the working folder and fails the test with the end of the log if
     *   EvoAl fails.
     *
     * @return the output folder of the run
     */
    static Path search(final Path workingFolder, final String configuration) throws IOException, InterruptedException {
        final Path evoalLangHome = evoalLangHome();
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
        final ProcessBuilder builder = new ProcessBuilder(command)
                .directory(directory)
                .redirectErrorStream(true)
                .redirectOutput(logFile);
        final String evoalLangHomeValue = evoalLangHome.toString();
        builder.environment().put(EVOAL_LANG_HOME_VARIABLE, evoalLangHomeValue);
        final Process process = builder.start();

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
