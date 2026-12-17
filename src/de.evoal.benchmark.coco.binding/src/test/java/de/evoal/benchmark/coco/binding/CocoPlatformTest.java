package de.evoal.benchmark.coco.binding;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Checks the platform names of {@link CocoPlatform}, which run without the native library.
 */
public class CocoPlatformTest {
    @Nested
    @DisplayName("given an operating system and an architecture of the JVM")
    class Properties {
        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "Linux    | amd64   | linux-x86_64",
                "Linux    | x86_64  | linux-x86_64",
                "Linux    | aarch64 | linux-aarch64",
                "Linux    | arm64   | linux-aarch64",
                "Mac OS X | aarch64 | macos-aarch64",
                "Mac OS X | arm64   | macos-aarch64",
                "Mac OS X | x86_64  | macos-x86_64",
                "Windows 11 | amd64 | windows-11-x86_64",
                "FreeBSD  | riscv64 | freebsd-riscv64"})
        public void nameIsTheFolderOfTheLibrary(final String osName, final String osArch, final String folder) {
            // when
            final String platform = CocoPlatform.name(osName, osArch);

            // then
            Assertions.assertEquals(folder, platform);
        }
    }

    @Nested
    @DisplayName("given the running JVM")
    class RunningJvm {
        @Test
        public void nameFollowsTheLibraryFolders() {
            // when
            final String platform = CocoPlatform.name();

            // then
            final boolean isFolderName = platform.matches("[a-z0-9-]+-[a-z0-9_]+");
            Assertions.assertTrue(isFolderName, platform);
        }
    }
}
