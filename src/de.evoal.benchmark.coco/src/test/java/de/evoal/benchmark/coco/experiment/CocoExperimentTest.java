package de.evoal.benchmark.coco.experiment;

import java.io.File;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.languages.ModuleLoaderBase;
import de.evoal.core.api.utils.EvoAlShutDownException;

import de.evoal.benchmark.coco.main.CocoExperimentState;

/**
 * Checks the output folders of the configurations of the COCO experiment and that it rejects overrides.
 */
public class CocoExperimentTest {
    private static final File OUTPUT_FOLDER = new File("output");

    @Nested
    @DisplayName("given a configuration file")
    class ConfigurationFile {
        @ParameterizedTest
        @CsvSource({"ea-d2.ol, ea-d2", "ea.v2.d2.ol, ea.v2.d2", "d2, d2", "configurations/ea-d2.ol, ea-d2", ".ol, .ol"})
        public void folderIsTheFileNameWithoutOlExtension(final String configurationFile, final String expectedFolder) {
            // when
            final String folder = CocoExperiment.folderName(configurationFile);

            // then
            Assertions.assertEquals(expectedFolder, folder);
        }
    }

    @Nested
    @DisplayName("given several configuration files")
    class ConfigurationFiles {
        @Test
        public void filesWithDifferentNamesGetTheirOwnFolders() {
            // given
            final List<String> configurations = List.of("ea.v2.d2.ol", "ea.v3.d2.ol");

            // when
            final Map<String, File> folders = CocoExperiment.configurationFolders(configurations, OUTPUT_FOLDER);

            // then
            Assertions.assertEquals(new File(OUTPUT_FOLDER, "ea.v2.d2"), folders.get("ea.v2.d2.ol"));
            Assertions.assertEquals(new File(OUTPUT_FOLDER, "ea.v3.d2"), folders.get("ea.v3.d2.ol"));
        }

        @Test
        public void filesWithTheSameFolderAreRejected() {
            // given
            final List<String> configurations = List.of("a/x.ol", "b/x.ol");

            // when
            final IllegalArgumentException failure = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> CocoExperiment.configurationFolders(configurations, OUTPUT_FOLDER));

            // then
            Assertions.assertTrue(failure.getMessage().contains("a/x.ol"), failure.getMessage());
            Assertions.assertTrue(failure.getMessage().contains("b/x.ol"), failure.getMessage());
        }
    }

    @Nested
    @DisplayName("given overrides on the command line")
    class GivenOverrides {
        @Test
        public void experimentStopsWithExitCode3BeforeItReadsAnything() throws Exception {
            // given
            final Map<String, Object> entries = Map.of(CoreBlackboardEntries.OVERRIDES,
                                                       List.of("/algorithm/'size-of-population' := 40"));
            final CocoExperiment experiment = CocoExperimentHarness.createExperiment(entries, new CocoExperimentState(),
                                                                                     null, null);

            // when
            final EvoAlShutDownException failure = Assertions.assertThrows(EvoAlShutDownException.class,
                                                                           experiment::run);

            // then
            Assertions.assertEquals(ModuleLoaderBase.INVALID_CONFIGURATION, failure.getErrorCode());
        }

        @Test
        public void experimentWithoutOverridesGoesOn() throws Exception {
            // given: no configurations either, so the experiment fails at the next step
            final Map<String, Object> entries = Map.of(CoreBlackboardEntries.OVERRIDES, List.of());
            final CocoExperiment experiment = CocoExperimentHarness.createExperiment(entries, new CocoExperimentState(),
                                                                                     null, null);

            // when
            final IllegalStateException failure = Assertions.assertThrows(IllegalStateException.class, experiment::run);

            // then
            Assertions.assertTrue(failure.getMessage().contains(CocoBlackboardEntries.CONFIGURATIONS),
                                  failure.getMessage());
        }
    }
}
