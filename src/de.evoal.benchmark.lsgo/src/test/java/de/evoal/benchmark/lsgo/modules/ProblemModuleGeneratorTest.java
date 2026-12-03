package de.evoal.benchmark.lsgo.modules;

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

import de.evoal.benchmark.lsgo.functions.LsgoFunction;

/**
 * Checks the problem modules that the build generates into the classes (see
 *   {@link ProblemModuleGenerator}). {@code ProblemModulesIT} runs them with EvoAl.
 */
public class ProblemModuleGeneratorTest {
    private static final Pattern FEATURE = Pattern.compile("data 'x:(\\d+)'");

    private static List<Integer> features(final String text) {
        final List<Integer> result = new ArrayList<>();
        final Matcher matcher = FEATURE.matcher(text);
        while(matcher.find()) {
            final String number = matcher.group(1);
            final int feature = Integer.parseInt(number);
            result.add(feature);
        }

        return result;
    }

    static Stream<Integer> functions() {
        return Stream.iterate(1, n -> n <= LsgoFunction.FUNCTION_COUNT, n -> n + 1);
    }

    private static String module(final String name) throws IOException {
        try(InputStream stream =
                ProblemModuleGeneratorTest.class.getResourceAsStream("/de/evoal/benchmark/lsgo/" + name)) {
            Assertions.assertNotNull(stream, name + " was not generated");
            final byte[] bytes = stream.readAllBytes();

            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    @Nested
    @DisplayName("given the generated modules of an LSGO function")
    class ModulesOfAFunction {
        @ParameterizedTest(name = "f{0}")
        @MethodSource("de.evoal.benchmark.lsgo.modules.ProblemModuleGeneratorTest#functions")
        public void dataModuleHasTheVariablesTheirBoundsAndTheBuildingBlocks(final int number) throws IOException {
            // given
            final LsgoFunction function = LsgoFunction.of(number);

            // when
            final String ddl = module("f" + number + ".ddl");

            // then
            Assertions.assertTrue(ddl.contains("module 'de.evoal.benchmark.lsgo.f" + number + "' {"));

            final List<Integer> variables = new ArrayList<>();
            final Matcher matcher = Pattern.compile("quotient real data 'x:(\\d+)';").matcher(ddl);
            while(matcher.find()) {
                final String variableNumber = matcher.group(1);
                final int variable = Integer.parseInt(variableNumber);
                variables.add(variable);
            }
            Assertions.assertEquals(IntStream.range(0, function.dimension()).boxed().toList(), variables);
            Assertions.assertTrue(ddl.contains("quotient real data 'y:0';"));

            final String lower = "@LowerBoundary { boundary := " + function.lowerBound() + "; inclusive := true; }";
            final String upper = "@UpperBoundary { boundary := " + function.upperBound() + "; inclusive := true; }";
            Assertions.assertEquals(function.dimension(), ddl.split(Pattern.quote(lower), -1).length - 1,
                                    "lower bounds");
            Assertions.assertEquals(function.dimension(), ddl.split(Pattern.quote(upper), -1).length - 1,
                                    "upper bounds");

            final List<List<Integer>> blocks = ddl.lines()
                                                  .filter(line -> line.contains("'building-block'("))
                                                  .map(ProblemModuleGeneratorTest::features)
                                                  .toList();
            Assertions.assertEquals(function.subcomponents(), blocks);
            Assertions.assertEquals(!blocks.isEmpty(),
                                    ddl.contains("import \"definitions\" from 'de.evoal.optimisation.constraint';"));
        }

        @ParameterizedTest(name = "f{0}")
        @MethodSource("de.evoal.benchmark.lsgo.modules.ProblemModuleGeneratorTest#functions")
        public void problemModuleSearchesForTheVariablesInTheirOrder(final int number) throws IOException {
            // given
            final LsgoFunction function = LsgoFunction.of(number);

            // when
            final String ol = module("f" + number + ".ol");

            // then
            Assertions.assertTrue(ol.contains("import \"data\" from 'de.evoal.benchmark.lsgo.f" + number + "';"));
            Assertions.assertTrue(ol.contains("module de.evoal.benchmark.lsgo.f" + number + " {"));
            Assertions.assertTrue(ol.contains("specify problem 'lsgo-f" + number + "' {"));
            Assertions.assertTrue(ol.contains("function := " + number + ";"));
            Assertions.assertTrue(ol.contains("and minimise data 'y:0'"));

            final String search = ol.substring(ol.indexOf("search for"), ol.indexOf("map with"));
            Assertions.assertEquals(IntStream.range(0, function.dimension()).boxed().toList(), features(search));
        }
    }
}
