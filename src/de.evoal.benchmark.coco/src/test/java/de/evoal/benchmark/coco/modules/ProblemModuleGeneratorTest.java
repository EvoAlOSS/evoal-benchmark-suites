package de.evoal.benchmark.coco.modules;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import de.evoal.benchmark.coco.main.CocoSuites;

/**
 * Checks the BBOB problem modules that the build generates into the classes (see
 *   {@link ProblemModuleGenerator}).
 */
public class ProblemModuleGeneratorTest {
    static Stream<Integer> dimensions() {
        return CocoSuites.DIMENSIONS.stream();
    }

    private static List<Integer> matches(final Pattern pattern, final String text) {
        final List<Integer> result = new ArrayList<>();
        final Matcher matcher = pattern.matcher(text);
        while(matcher.find()) {
            final String number = matcher.group(1);
            final int value = Integer.parseInt(number);
            result.add(value);
        }

        return result;
    }

    private static String module(final String name) throws IOException {
        try(InputStream stream =
                ProblemModuleGeneratorTest.class.getResourceAsStream("/de/evoal/benchmark/coco/bbob/" + name)) {
            Assertions.assertNotNull(stream, name + " was not generated");
            final byte[] bytes = stream.readAllBytes();

            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    @Nested
    @DisplayName("given the generated modules of a BBOB dimension")
    class ModulesOfADimension {
        @ParameterizedTest(name = "d{0}")
        @MethodSource("de.evoal.benchmark.coco.modules.ProblemModuleGeneratorTest#dimensions")
        public void dataModuleHasTheVariablesAndTheirBounds(final int dimension) throws IOException {
            // when
            final String ddl = module("d" + dimension + ".ddl");

            // then
            Assertions.assertTrue(ddl.contains("module 'de.evoal.benchmark.coco.bbob.d" + dimension + "' {"));
            Assertions.assertEquals(IntStream.range(0, dimension).boxed().toList(),
                                    matches(Pattern.compile("quotient real data 'x:(\\d+)';"), ddl));
            Assertions.assertTrue(ddl.contains("quotient real data 'y:0';"));

            final String lower = "@LowerBoundary { boundary := -5.0; inclusive := true; }";
            final String upper = "@UpperBoundary { boundary := 5.0; inclusive := true; }";
            Assertions.assertEquals(dimension, ddl.split(Pattern.quote(lower), -1).length - 1, "lower bounds");
            Assertions.assertEquals(dimension, ddl.split(Pattern.quote(upper), -1).length - 1, "upper bounds");
        }

        @ParameterizedTest(name = "d{0}")
        @MethodSource("de.evoal.benchmark.coco.modules.ProblemModuleGeneratorTest#dimensions")
        public void problemModuleSearchesForTheVariablesInTheirOrder(final int dimension) throws IOException {
            // when
            final String ol = module("d" + dimension + ".ol");

            // then
            Assertions.assertTrue(ol.contains("import \"data\" from 'de.evoal.benchmark.coco.bbob.d" + dimension
                                              + "';"));
            Assertions.assertTrue(ol.contains("module de.evoal.benchmark.coco.bbob.d" + dimension + " {"));
            Assertions.assertTrue(ol.contains("specify problem 'bbob-d" + dimension + "' {"));
            Assertions.assertTrue(ol.contains("map with 'coco-experiment-problem' {}"));
            Assertions.assertTrue(ol.contains("and minimise data 'y:0'"));

            final String search = ol.substring(ol.indexOf("search for"), ol.indexOf("map with"));
            Assertions.assertEquals(IntStream.range(0, dimension).boxed().toList(),
                                    matches(Pattern.compile("data 'x:(\\d+)'"), search));
        }
    }
}
