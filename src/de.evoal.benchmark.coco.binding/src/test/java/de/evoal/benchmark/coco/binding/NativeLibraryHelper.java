package de.evoal.benchmark.coco.binding;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;

/**
 * Finds the native library that {@link CocoJNI} would load for the tests that load it. Without the
 *   library the tests skip, so the binding builds on a platform without one. If the system property
 *   {@value #REQUIRED_PROPERTY} is {@code true} (the pipeline sets it), they fail instead, so that a
 *   build without the library does not pass unnoticed.
 */
final class NativeLibraryHelper {
    /**
     * The system property that makes the native library required.
     */
    static final String REQUIRED_PROPERTY = "evoal.coco.library.required";

    private NativeLibraryHelper() {
    }

    /**
     * @return the library of the platform in the classes of the binding.
     */
    private static Path libraryOfThePlatform() throws URISyntaxException {
        // CocoPlatform, not CocoJNI, whose initialisation would load the library
        final URI location = CocoPlatform.class.getProtectionDomain()
                                               .getCodeSource()
                                               .getLocation()
                                               .toURI();
        final Path classes = Path.of(location);
        final String platform = CocoPlatform.name();
        final String library = System.mapLibraryName("CocoJNI");

        return classes.resolve("de/evoal/benchmark/coco/binding/lib/" + platform + "/" + library);
    }

    /**
     * Requires the native library that {@link CocoJNI} would load: the file of the system property
     *   {@value CocoJNI#LIBRARY_PROPERTY} if it is set, otherwise the library of the platform in the
     *   classes of the binding. If the file is missing, it skips the calling test (or its class, from
     *   {@code @BeforeAll}), or fails it if the system property {@value #REQUIRED_PROPERTY} is
     *   {@code true}.
     *
     * @return the library file.
     */
    static Path requireLibraryOfThePlatform() throws URISyntaxException {
        // a constant, so reading it does not initialise CocoJNI
        final String configuredLibrary = System.getProperty(CocoJNI.LIBRARY_PROPERTY);
        final Path file = configuredLibrary == null ? libraryOfThePlatform() : Path.of(configuredLibrary);
        final String platform = CocoPlatform.name();
        final String message = "no native library for " + platform + ": " + file;

        final boolean exists = Files.isRegularFile(file);
        final boolean isRequired = Boolean.getBoolean(REQUIRED_PROPERTY);
        if(!exists && isRequired) {
            final String failure = message + " (system property " + REQUIRED_PROPERTY + ")";
            Assertions.fail(failure);
        }
        Assumptions.assumeTrue(exists, message);

        return file;
    }
}
