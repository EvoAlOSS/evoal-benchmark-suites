package de.evoal.benchmark.coco.modules;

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

/**
 * Writes the problem modules of the BBOB suite, one per dimension D: the DDL module
 *   {@code d<D>.ddl} with the variables 'x:0' to 'x:<D-1>' in [-5, 5] and the value 'y:0', and
 *   the OL module {@code d<D>.ol} with the problem 'bbob-d<D>' for the COCO experiment. The build
 *   runs it (process-classes) with the templates of {@code src/main/templates}, so the modules are
 *   part of the plugin's jar; JMustache is only needed at build time.
 *
 * Usage: {@code ProblemModuleGenerator <template folder> <output folder>}; the output folder is
 *   the folder of the package {@code de.evoal.benchmark.coco.bbob}.
 */
public final class ProblemModuleGenerator {
    /**
     * The dimensions of the BBOB suite.
     */
    public static final List<Integer> DIMENSIONS = List.of(2, 3, 5, 10, 20, 40);

    /**
     * The bounds of the variables of the BBOB functions (COCO's region of interest).
     */
    public static final double BOUND = 5.0;

    /**
     * The number of search features per line of {@code search for}.
     */
    private static final int FEATURES_PER_LINE = 10;

    private ProblemModuleGenerator() {
    }

    public static void main(final String[] arguments) throws IOException {
        if (arguments.length != 2) {
            throw new IllegalArgumentException("Usage: ProblemModuleGenerator <template folder> <output folder>");
        }
        generate(Path.of(arguments[0]), Path.of(arguments[1]));
    }

    /**
     * Writes the DDL and OL modules of all dimensions into the output folder.
     */
    public static void generate(final Path templates, final Path output) throws IOException {
        final Mustache.Compiler compiler = Mustache.compiler().escapeHTML(false);
        final Template ddl = compiler.compile(Files.readString(templates.resolve("bbob-dimension.ddl.mustache"), StandardCharsets.UTF_8));
        final Template ol = compiler.compile(Files.readString(templates.resolve("bbob-dimension.ol.mustache"), StandardCharsets.UTF_8));

        Files.createDirectories(output);
        for (final int dimension : DIMENSIONS) {
            final Map<String, Object> context = context(dimension);
            Files.writeString(output.resolve("d" + dimension + ".ddl"), ddl.execute(context), StandardCharsets.UTF_8);
            Files.writeString(output.resolve("d" + dimension + ".ol"), ol.execute(context), StandardCharsets.UTF_8);
        }
    }

    private static Map<String, Object> context(final int dimension) {
        final Map<String, Object> context = new HashMap<>();
        context.put("dimension", dimension);
        context.put("lastIndex", dimension - 1);
        context.put("lowerBound", Double.toString(-BOUND));
        context.put("upperBound", Double.toString(BOUND));
        context.put("variables", IntStream.range(0, dimension).boxed().toList());
        context.put("searchLines", searchLines(dimension));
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
            final String line = IntStream.range(start, end).mapToObj(i -> "data 'x:" + i + "'").collect(Collectors.joining(", "));
            lines.add(end < dimension ? line + "," : line);
        }
        return lines;
    }
}
