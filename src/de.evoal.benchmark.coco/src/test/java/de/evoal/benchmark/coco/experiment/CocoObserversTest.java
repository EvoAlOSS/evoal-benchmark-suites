package de.evoal.benchmark.coco.experiment;

import java.io.IOException;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Checks that the inputs of COCO's observer on which COCO fails or overflows its buffers are
 *   rejected before COCO gets them.
 */
public class CocoObserversTest {
    private static final String RESULT_FOLDER = "evoal";

    /**
     * Checks that the call fails with an {@link IllegalArgumentException} whose message names the
     *   parameter.
     */
    private static void assertRejected(final String parameter, final Executable call) {
        final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class, call);
        final String message = failure.getMessage();
        final boolean namesParameter = message.contains(parameter);
        Assertions.assertTrue(namesParameter, message);
    }

    private static boolean isPosix(final Path folder) throws IOException {
        final FileStore store = Files.getFileStore(folder);

        return store.supportsFileAttributeView("posix");
    }

    private static FileAttribute<Set<PosixFilePermission>> permissions(final String permissions) {
        final Set<PosixFilePermission> permissionSet = PosixFilePermissions.fromString(permissions);
        return PosixFilePermissions.asFileAttribute(permissionSet);
    }

    @Nested
    @DisplayName("given observer options")
    class Options {
        @Test
        public void algorithmInfoOfManyBytesIsRejected() {
            // given: 2600 characters, 5200 bytes
            final String algorithmInfo = "\u00e9".repeat(2600);

            // when / then
            assertRejected(CocoBlackboardEntries.ALGORITHM_INFO,
                           () -> CocoObservers.checkOptions(RESULT_FOLDER, "EvoAl", algorithmInfo));
        }

        @ParameterizedTest
        @ValueSource(strings = {"say \"hi\"", "sigma: 0.5", "x base_evaluation_triggers 1", "result_folder elsewhere",
                                "with prefix", "two\nlines"})
        public void algorithmInfoWithDelimiterOrKeyIsRejected(final String algorithmInfo) {
            // when / then
            assertRejected(CocoBlackboardEntries.ALGORITHM_INFO,
                           () -> CocoObservers.checkOptions(RESULT_FOLDER, "EvoAl", algorithmInfo));
        }

        @Test
        public void algorithmNameOfFewBytesIsAccepted() {
            // given: 341 characters, 1023 bytes
            final String algorithmName = "\u20ac".repeat(341);

            // when / then
            Assertions.assertDoesNotThrow(() -> CocoObservers.checkOptions(RESULT_FOLDER, algorithmName, ""));
        }

        @Test
        public void algorithmNameOfManyBytesIsRejected() {
            // given: 400 characters, 1200 bytes
            final String algorithmName = "\u20ac".repeat(400);

            // when / then
            assertRejected(CocoBlackboardEntries.ALGORITHM_NAME,
                           () -> CocoObservers.checkOptions(RESULT_FOLDER, algorithmName, ""));
        }

        @ParameterizedTest
        @ValueSource(strings = {"say \"hi\"", "CMA-ES: default", "x base_evaluation_triggers 1",
                                "uses log_target_precision", "lin_target_precision", "my prefix", "outer_folder",
                                "default settings", "two\nlines", "two\rlines"})
        public void algorithmNameWithDelimiterOrKeyIsRejected(final String algorithmName) {
            // when / then
            assertRejected(CocoBlackboardEntries.ALGORITHM_NAME,
                           () -> CocoObservers.checkOptions(RESULT_FOLDER, algorithmName, ""));
        }

        @ParameterizedTest
        @ValueSource(strings = {"evoal", "random-search_1.2", "A1"})
        public void folderNameIsAccepted(final String resultFolder) {
            // when / then
            Assertions.assertDoesNotThrow(() -> CocoObservers.checkOptions(resultFolder, "EvoAl", ""));
        }

        @Test
        public void longAlgorithmInfoIsRejected() {
            // given
            final String algorithmInfo = "i".repeat(5 * 1024);

            // when / then
            assertRejected(CocoBlackboardEntries.ALGORITHM_INFO,
                           () -> CocoObservers.checkOptions(RESULT_FOLDER, "EvoAl", algorithmInfo));
        }

        @Test
        public void longAlgorithmNameIsRejected() {
            // given
            final String algorithmName = "a".repeat(1024);

            // when / then
            assertRejected(CocoBlackboardEntries.ALGORITHM_NAME,
                           () -> CocoObservers.checkOptions(RESULT_FOLDER, algorithmName, ""));
        }

        @Test
        public void longResultFolderIsAccepted() {
            // given: with the options before the algorithm name 219 characters, COCO's limit
            final String resultFolder = "r".repeat(187);

            // when / then
            Assertions.assertDoesNotThrow(() -> CocoObservers.checkOptions(resultFolder, "EvoAl", ""));
        }

        @Test
        public void longResultFolderIsRejected() {
            // given
            final String resultFolder = "r".repeat(188);

            // when / then
            assertRejected(CocoBlackboardEntries.RESULT_FOLDER,
                           () -> CocoObservers.checkOptions(resultFolder, "EvoAl", ""));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "two words", "\"quoted\"", ".", "..", "../x", "a/b", "a\\b", "r\u00e9sultat",
                                "a:b"})
        public void resultFolderThatIsNoFolderNameIsRejected(final String resultFolder) {
            // when / then
            assertRejected(CocoBlackboardEntries.RESULT_FOLDER,
                           () -> CocoObservers.checkOptions(resultFolder, "EvoAl", ""));
        }

        @ParameterizedTest
        @ValueSource(strings = {"base_evaluation_triggers", "x-precision_x", "prefix", "outer_folder"})
        public void resultFolderWithAnOptionKeyIsRejected(final String resultFolder) {
            // when / then
            assertRejected(CocoBlackboardEntries.RESULT_FOLDER,
                           () -> CocoObservers.checkOptions(resultFolder, "EvoAl", ""));
        }

        @Test
        public void usualOptionsAreAccepted() {
            // when / then
            Assertions.assertDoesNotThrow(
                    () -> CocoObservers.checkOptions(RESULT_FOLDER, "EvoAl", "random search, D = 2"));
        }
    }

    @Nested
    @DisplayName("given a working folder")
    class WorkingFolder {
        @TempDir
        private Path workingFolder;

        @Test
        public void dataFolderThatIsAFileIsRejected() throws IOException {
            // given
            final Path dataFolder = workingFolder.resolve(CocoObservers.DATA_FOLDER);
            Files.createFile(dataFolder);

            // when / then
            Assertions.assertThrows(IllegalStateException.class,
                                    () -> CocoObservers.checkDataFolder(dataFolder, RESULT_FOLDER));
        }

        @Test
        public void dataFolderWithoutSearchPermissionIsRejected() throws IOException {
            // given
            final boolean isPosix = isPosix(workingFolder);
            Assumptions.assumeTrue(isPosix, "POSIX permissions");
            final Path dataFolder = workingFolder.resolve(CocoObservers.DATA_FOLDER);
            final FileAttribute<Set<PosixFilePermission>> noSearch = permissions("rw-------");
            Files.createDirectory(dataFolder, noSearch);
            final boolean isSearchable = Files.isExecutable(dataFolder);
            Assumptions.assumeFalse(isSearchable, "the user can search every folder (root)");

            // when / then
            Assertions.assertThrows(IllegalStateException.class,
                                    () -> CocoObservers.checkDataFolder(dataFolder, RESULT_FOLDER));
        }

        @Test
        public void existingDataFolderIsAccepted() throws IOException {
            // given
            final Path dataFolder = workingFolder.resolve(CocoObservers.DATA_FOLDER);
            Files.createDirectory(dataFolder);

            // when / then
            Assertions.assertDoesNotThrow(() -> CocoObservers.checkDataFolder(dataFolder, RESULT_FOLDER));
        }

        @Test
        public void missingDataFolderIsAccepted() {
            // given
            final Path dataFolder = workingFolder.resolve(CocoObservers.DATA_FOLDER);

            // when / then
            Assertions.assertDoesNotThrow(() -> CocoObservers.checkDataFolder(dataFolder, RESULT_FOLDER));
        }

        @Test
        public void readOnlyWorkingFolderIsRejected() throws IOException {
            // given
            final boolean isPosix = isPosix(workingFolder);
            Assumptions.assumeTrue(isPosix, "POSIX permissions");
            final Path readOnlyFolder = workingFolder.resolve("read-only");
            final FileAttribute<Set<PosixFilePermission>> readOnly = permissions("r-xr-xr-x");
            Files.createDirectory(readOnlyFolder, readOnly);
            final boolean isWritable = Files.isWritable(readOnlyFolder);
            Assumptions.assumeFalse(isWritable, "the user can write into read-only folders (root)");
            final Path dataFolder = readOnlyFolder.resolve(CocoObservers.DATA_FOLDER);

            // when / then
            Assertions.assertThrows(IllegalStateException.class,
                                    () -> CocoObservers.checkDataFolder(dataFolder, RESULT_FOLDER));
        }
    }

    @Nested
    @DisplayName("given a data folder with result folders")
    class ExistingResultFolders {
        @TempDir
        private Path dataFolder;

        private void createResultFolders(final int lastSuffix) throws IOException {
            final Path resultFolder = dataFolder.resolve(RESULT_FOLDER);
            Files.createDirectory(resultFolder);
            for(int suffix = 1; suffix <= lastSuffix; suffix++) {
                final String name = String.format("%s-%04d", RESULT_FOLDER, suffix);
                final Path nextFolder = dataFolder.resolve(name);
                Files.createDirectory(nextFolder);
            }
        }

        @Test
        public void freeNameAmongTheSuffixesIsAccepted() throws IOException {
            // given
            createResultFolders(9997);

            // when / then
            Assertions.assertDoesNotThrow(() -> CocoObservers.checkDataFolder(dataFolder, RESULT_FOLDER));
        }

        @Test
        public void noFreeNameIsRejected() throws IOException {
            // given
            createResultFolders(9998);

            // when
            final IllegalStateException failure = Assertions.assertThrows(IllegalStateException.class,
                    () -> CocoObservers.checkDataFolder(dataFolder, RESULT_FOLDER));

            // then
            final String message = failure.getMessage();
            final boolean namesParameter = message.contains(CocoBlackboardEntries.RESULT_FOLDER);
            Assertions.assertTrue(namesParameter, message);
        }
    }
}
