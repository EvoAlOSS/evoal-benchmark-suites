package de.evoal.benchmark.coco.binding;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Checks that the library of the platform computes the values of the Linux library
 *   ({@value #REFERENCE_FILE}, see {@link BbobValues}) up to a relative difference of
 *   {@value #TOLERANCE}. Both libraries are built with {@code -ffp-contract=off}, so they do the same
 *   arithmetic. They still link the C library's maths functions of their platform ({@code exp},
 *   {@code log}, {@code pow}, {@code sin}, {@code cos}), which can round differently in the last bit,
 *   and the rotated, ill-conditioned BBOB functions amplify that. In the pipeline, the test runs only
 *   on Linux. On a Mac it runs with the binding's tests before a release.
 */
public class BbobValuesTest {
    static final String REFERENCE_FILE = "bbob-values.txt";

    /**
     * The largest relative difference to the reference values.
     */
    static final double TOLERANCE = 1e-11;

    @BeforeAll
    static void libraryOfThePlatformExists() throws Exception {
        NativeLibraryHelper.requireLibraryOfThePlatform();
    }

    /**
     * @return the platform and its C library, for the failure message
     */
    private static String platform() {
        String libc = "";
        try {
            final ProcessBuilder builder = new ProcessBuilder("getconf", "GNU_LIBC_VERSION").redirectErrorStream(true);
            final Process process = builder.start();
            final byte[] bytes = process.getInputStream().readAllBytes();
            final String output = new String(bytes, StandardCharsets.UTF_8).trim();
            if(process.waitFor() == 0) {
                libc = ", " + output;
            }
        } catch(final IOException | InterruptedException e) {
            // not on Linux with glibc
        }
        final String system = System.getProperty("os.name") + " " + System.getProperty("os.version");

        return CocoPlatform.name() + ", " + system + libc;
    }

    private static List<BbobValues.Value> reference() throws IOException {
        try(InputStream stream = BbobValuesTest.class.getResourceAsStream(REFERENCE_FILE)) {
            Assertions.assertNotNull(stream, REFERENCE_FILE);
            final byte[] bytes = stream.readAllBytes();
            final String text = new String(bytes, StandardCharsets.UTF_8);
            final List<BbobValues.Value> values = new ArrayList<>();
            for(final String line : text.split("\n")) {
                if(!line.isBlank() && !line.startsWith("#")) {
                    final BbobValues.Value value = BbobValues.Value.parse(line);
                    values.add(value);
                }
            }

            return values;
        }
    }

    @Nested
    @DisplayName("given the values of the Linux library")
    class ValuesOfTheLinuxLibrary {
        @Test
        public void valuesEqualThoseOfTheLinuxLibrary() throws Exception {
            // given
            final List<BbobValues.Value> reference = reference();

            // when
            final List<BbobValues.Value> actual = BbobValues.compute(true);

            // then
            Assertions.assertEquals(reference.size(), actual.size(), "number of values");

            final List<String> differences = new ArrayList<>();
            for(int i = 0; i < reference.size(); i++) {
                final BbobValues.Value expected = reference.get(i);
                final BbobValues.Value value = actual.get(i);
                final String expectedKey = expected.function() + " " + expected.dimension() + " " + expected.point();
                final String key = value.function() + " " + value.dimension() + " " + value.point();
                Assertions.assertEquals(expectedKey, key, "order of the values");

                final double expectedMagnitude = Math.abs(expected.value());
                final double magnitude = Math.abs(value.value());
                final double scale = Math.max(expectedMagnitude, magnitude);
                final double difference = Math.abs(expected.value() - value.value());
                if(difference > TOLERANCE * scale) {
                    final double relative = difference / scale;
                    differences.add("f" + expected.function() + " D=" + expected.dimension() + " point "
                            + expected.point() + ": " + value.value() + " instead of " + expected.value()
                            + " (relative " + relative + ")");
                }
            }
            final String message = "values that differ from the Linux library by more than " + TOLERANCE + " on "
                    + platform() + ":\n" + String.join("\n", differences);
            Assertions.assertTrue(differences.isEmpty(), message);
        }
    }
}
