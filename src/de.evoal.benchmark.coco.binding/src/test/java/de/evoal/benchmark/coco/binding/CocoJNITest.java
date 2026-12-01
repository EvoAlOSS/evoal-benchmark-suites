package de.evoal.benchmark.coco.binding;

import java.io.File;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the system property {@value CocoJNI#LIBRARY_PROPERTY}. The library is loaded once per
 *   JVM, so every case loads it in a JVM of its own ({@link LibraryProbe}).
 */
public class CocoJNITest {
    private static Path builtLibrary;

    @TempDir
    private Path workingFolder;

    /**
     * Checks that the probe ended with the exit code and that its output contains the text.
     */
    private static void assertProbe(final Result result, final int exitCode, final String text) {
        final String output = result.output();
        Assertions.assertEquals(exitCode, result.exitCode(), output);

        final boolean containsText = output.contains(text);
        Assertions.assertTrue(containsText, output);
    }

    /**
     * @return the folder or jar from which the class was loaded.
     */
    private static Path folderOf(final Class<?> type) throws URISyntaxException {
        final URI location = type.getProtectionDomain()
                                 .getCodeSource()
                                 .getLocation()
                                 .toURI();

        return Path.of(location);
    }

    @BeforeAll
    static void libraryOfThePlatformExists() throws Exception {
        final Path classes = folderOf(CocoJNI.class);
        final String library = System.mapLibraryName("CocoJNI");
        final String platform = CocoJNI.platform();
        builtLibrary = classes.resolve("de/evoal/benchmark/coco/binding/lib/" + platform + "/" + library);

        final boolean libraryExists = Files.isRegularFile(builtLibrary);
        Assumptions.assumeTrue(libraryExists, "no native library " + builtLibrary);
    }

    /**
     * Runs {@link LibraryProbe} in a new JVM with the system properties.
     *
     * @return the exit code and the output of the JVM.
     */
    private Result probe(final String... properties) throws Exception {
        final Path classes = folderOf(CocoJNI.class);
        final Path testClasses = folderOf(LibraryProbe.class);
        final String java = ProcessHandle.current()
                                         .info()
                                         .command()
                                         .orElse("java");
        final String classPath = classes + File.pathSeparator + testClasses;
        final String probeClass = LibraryProbe.class.getName();

        final List<String> command = new ArrayList<>();
        command.add(java);
        command.add("--enable-native-access=ALL-UNNAMED");
        command.add("-cp");
        command.add(classPath);
        for(final String property : properties) {
            command.add(property);
        }
        command.add(probeClass);

        final File folder = workingFolder.toFile();
        final Path output = workingFolder.resolve("probe.log");
        final File outputFile = output.toFile();
        final Process process = new ProcessBuilder(command).directory(folder)
                                                           .redirectErrorStream(true)
                                                           .redirectOutput(outputFile)
                                                           .start();
        final boolean hasEnded = process.waitFor(1, TimeUnit.MINUTES);
        Assertions.assertTrue(hasEnded, "the probe ends");

        final int exitCode = process.exitValue();
        final String text = Files.readString(output, StandardCharsets.UTF_8);

        return new Result(exitCode, text);
    }

    private record Result(int exitCode, String output) {
    }

    @Nested
    @DisplayName("given the absolute path of the library")
    class AbsolutePath {
        @Test
        public void libraryIsLoadedWithoutACopy() throws Exception {
            // given: no temporary folder for a copy
            final Path missingFolder = workingFolder.resolve("no-temporary-folder");

            // when
            final Result result = probe("-D" + CocoJNI.LIBRARY_PROPERTY + "=" + builtLibrary,
                                        "-Djava.io.tmpdir=" + missingFolder);

            // then
            assertProbe(result, 0, LibraryProbe.LOADED);
        }
    }

    @Nested
    @DisplayName("given a relative path")
    class RelativePath {
        @Test
        public void loadingFailsWithThePath() throws Exception {
            // given
            final String relativePath = "lib/" + builtLibrary.getFileName();

            // when
            final Result result = probe("-D" + CocoJNI.LIBRARY_PROPERTY + "=" + relativePath);

            // then
            assertProbe(result, 1, "must be an absolute path, not " + relativePath);
        }
    }

    @Nested
    @DisplayName("given the path of a missing file")
    class MissingFile {
        @Test
        public void loadingFailsWithThePath() throws Exception {
            // given
            final Path missingLibrary = workingFolder.resolve("missing")
                                                     .resolve(builtLibrary.getFileName());

            // when
            final Result result = probe("-D" + CocoJNI.LIBRARY_PROPERTY + "=" + missingLibrary);

            // then
            assertProbe(result, 1, missingLibrary + " of the COCO binding");
            assertProbe(result, 1, "does not exist");
        }
    }

    @Nested
    @DisplayName("given the path of a folder")
    class Folder {
        @Test
        public void loadingFailsWithThePath() throws Exception {
            // when
            final Result result = probe("-D" + CocoJNI.LIBRARY_PROPERTY + "=" + workingFolder);

            // then
            assertProbe(result, 1, workingFolder + " of the COCO binding");
            assertProbe(result, 1, "is a folder");
        }
    }
}
