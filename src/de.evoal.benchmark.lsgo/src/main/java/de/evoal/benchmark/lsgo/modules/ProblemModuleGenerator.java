package de.evoal.benchmark.lsgo.modules;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.samskivert.mustache.Mustache;
import com.samskivert.mustache.Template;

import de.evoal.benchmark.lsgo.functions.LsgoFunction;

/**
 * Writes the problem modules of the 15 CEC 2013 LSGO functions: for function n, the DDL module
 *   {@code de/evoal/benchmark/lsgo/f<n>.ddl} with the variables, their bounds, the value and the
 *   subcomponents as building blocks, and the OL module {@code de/evoal/benchmark/lsgo/f<n>.ol}
 *   with the problem {@code 'lsgo-f<n>'}. The build runs it (process-classes) with the templates
 *   of {@code src/main/templates}, so the modules are part of the plugin's jar. JMustache is only
 *   needed at build time.
 *
 * Usage: {@code ProblemModuleGenerator <template folder> <output folder>}. The output folder is
 *   the folder of the package {@code de.evoal.benchmark.lsgo}.
 */
public final class ProblemModuleGenerator {
    /**
     * The number of search features per line of {@code search for}.
     */
    private static final int FEATURES_PER_LINE = 10;

    private static final String[] DESCRIPTIONS = {
        "shifted elliptic function",
        "shifted Rastrigin's function",
        "shifted Ackley's function",
        "7-nonseparable, 1-separable shifted and rotated elliptic function",
        "7-nonseparable, 1-separable shifted and rotated Rastrigin's function",
        "7-nonseparable, 1-separable shifted and rotated Ackley's function",
        "7-nonseparable, 1-separable shifted Schwefel's function",
        "20-nonseparable shifted and rotated elliptic function",
        "20-nonseparable shifted and rotated Rastrigin's function",
        "20-nonseparable shifted and rotated Ackley's function",
        "20-nonseparable shifted Schwefel's function",
        "shifted Rosenbrock's function",
        "shifted Schwefel's function with conforming overlapping subcomponents",
        "shifted Schwefel's function with conflicting overlapping subcomponents",
        "shifted Schwefel's function"
    };

    private ProblemModuleGenerator() {
    }

    public static void main(final String[] arguments) throws IOException {
        if (arguments.length != 2) {
            throw new IllegalArgumentException("Usage: ProblemModuleGenerator <template folder> <output folder>");
        }
        generate(Path.of(arguments[0]), Path.of(arguments[1]));
    }

    /**
     * Writes the DDL and OL modules of all functions into the output folder.
     */
    public static void generate(final Path templates, final Path output) throws IOException {
        final Mustache.Compiler compiler = Mustache.compiler().escapeHTML(false);
        final Template ddl = compiler.compile(Files.readString(templates.resolve("lsgo-function.ddl.mustache"), StandardCharsets.UTF_8));
        final Template ol = compiler.compile(Files.readString(templates.resolve("lsgo-function.ol.mustache"), StandardCharsets.UTF_8));

        Files.createDirectories(output);
        for (int number = 1; number <= LsgoFunction.FUNCTION_COUNT; number++) {
            final Map<String, Object> context = context(LsgoFunction.of(number));
            Files.writeString(output.resolve("f" + number + ".ddl"), ddl.execute(context), StandardCharsets.UTF_8);
            Files.writeString(output.resolve("f" + number + ".ol"), ol.execute(context), StandardCharsets.UTF_8);
        }
    }

    /**
     * @return the values of the templates for the function.
     */
    static Map<String, Object> context(final LsgoFunction function) {
        final int dimension = function.dimension();
        final List<List<Integer>> subcomponents = function.subcomponents();

        final Map<String, Object> context = new HashMap<>();
        context.put("number", function.number());
        context.put("description", DESCRIPTIONS[function.number() - 1]);
        context.put("dimension", dimension);
        context.put("lastIndex", dimension - 1);
        context.put("lowerBound", Double.toString(function.lowerBound()));
        context.put("upperBound", Double.toString(function.upperBound()));
        context.put("variables", IntStream.range(0, dimension).boxed().toList());
        context.put("searchLines", searchLines(dimension));
        context.put("hasBlocks", !subcomponents.isEmpty());
        context.put("blockCount", subcomponents.size());
        context.put("blocks", subcomponents.stream().map(ProblemModuleGenerator::features).toList());
        return context;
    }

    /**
     * @return the features of {@code search for}, {@value #FEATURES_PER_LINE} per line, separated
     *   by commas.
     */
    private static List<String> searchLines(final int dimension) {
        final List<String> lines = new ArrayList<>();
        for (int start = 0; start < dimension; start += FEATURES_PER_LINE) {
            final int end = Math.min(start + FEATURES_PER_LINE, dimension);
            final String line = features(IntStream.range(start, end).boxed().toList());
            lines.add(end < dimension ? line + "," : line);
        }
        return lines;
    }

    private static String features(final List<Integer> variables) {
        return variables.stream().map(i -> "data 'x:" + i + "'").collect(Collectors.joining(", "));
    }
}
