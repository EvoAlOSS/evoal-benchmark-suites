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

    /**
     * The number of search features per line of {@code search for}.
     */
    private static final int FEATURES_PER_LINE = 10;

    private ProblemModuleGenerator() {
    }

    /**
     * @return the template in the file
     */
    private static Template compile(final Mustache.Compiler compiler, final Path file) throws IOException {
        final String text = Files.readString(file, StandardCharsets.UTF_8);

        return compiler.compile(text);
    }

    /**
     * @return the values of the templates for the function.
     */
    static Map<String, Object> context(final LsgoFunction function) {
        final int number = function.number();
        final int dimension = function.dimension();
        final List<List<Integer>> subcomponents = function.subcomponents();
        final String description = DESCRIPTIONS[number - 1];
        final double lowerBound = function.lowerBound();
        final double upperBound = function.upperBound();
        final String lowerBoundText = Double.toString(lowerBound);
        final String upperBoundText = Double.toString(upperBound);
        final List<Integer> variables = IntStream.range(0, dimension).boxed().toList();
        final List<String> searchLines = searchLines(dimension);
        final boolean hasBlocks = !subcomponents.isEmpty();
        final int blockCount = subcomponents.size();
        final List<String> blocks = subcomponents.stream().map(ProblemModuleGenerator::features).toList();

        final Map<String, Object> context = new HashMap<>();
        context.put("number", number);
        context.put("description", description);
        context.put("dimension", dimension);
        context.put("lastIndex", dimension - 1);
        context.put("lowerBound", lowerBoundText);
        context.put("upperBound", upperBoundText);
        context.put("variables", variables);
        context.put("searchLines", searchLines);
        context.put("hasBlocks", hasBlocks);
        context.put("blockCount", blockCount);
        context.put("blocks", blocks);

        return context;
    }

    private static String features(final List<Integer> variables) {
        return variables.stream()
                        .map(i -> "data 'x:" + i + "'")
                        .collect(Collectors.joining(", "));
    }

    /**
     * Writes the DDL and OL modules of all functions into the output folder.
     */
    public static void generate(final Path templates, final Path output) throws IOException {
        final Mustache.Compiler compiler = Mustache.compiler().escapeHTML(false);
        final Path ddlTemplate = templates.resolve("lsgo-function.ddl.mustache");
        final Path olTemplate = templates.resolve("lsgo-function.ol.mustache");
        final Template ddl = compile(compiler, ddlTemplate);
        final Template ol = compile(compiler, olTemplate);

        Files.createDirectories(output);
        for(int number = 1; number <= LsgoFunction.FUNCTION_COUNT; number++) {
            final LsgoFunction function = LsgoFunction.of(number);
            final Map<String, Object> context = context(function);
            final Path ddlFile = output.resolve("f" + number + ".ddl");
            final Path olFile = output.resolve("f" + number + ".ol");
            final String ddlText = ddl.execute(context);
            final String olText = ol.execute(context);
            Files.writeString(ddlFile, ddlText, StandardCharsets.UTF_8);
            Files.writeString(olFile, olText, StandardCharsets.UTF_8);
        }
    }

    /**
     * Generates the modules at build time.
     *
     * @param arguments the template folder and the output folder
     * @throws IOException if a template cannot be read or a module cannot be written
     */
    public static void main(final String[] arguments) throws IOException {
        if(arguments.length != 2) {
            throw new IllegalArgumentException("Usage: ProblemModuleGenerator <template folder> <output folder>");
        }
        final Path templates = Path.of(arguments[0]);
        final Path output = Path.of(arguments[1]);
        generate(templates, output);
    }

    /**
     * @return the features of {@code search for}, {@value #FEATURES_PER_LINE} per line, separated
     *   by commas.
     */
    private static List<String> searchLines(final int dimension) {
        final List<String> lines = new ArrayList<>();
        for(int start = 0; start < dimension; start += FEATURES_PER_LINE) {
            final int end = Math.min(start + FEATURES_PER_LINE, dimension);
            final List<Integer> variables = IntStream.range(start, end).boxed().toList();
            final String line = features(variables);
            lines.add(end < dimension ? line + "," : line);
        }
        return lines;
    }
}
