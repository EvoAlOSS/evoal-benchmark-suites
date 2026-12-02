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

import de.evoal.benchmark.coco.main.CocoSuites;

/**
 * Writes the problem modules of the BBOB suite, one per dimension D: the DDL module
 *   {@code d<D>.ddl} with the variables 'x:0' to 'x:<D-1>' in [-5, 5] and the value 'y:0', and
 *   the OL module {@code d<D>.ol} with the problem 'bbob-d<D>' for the COCO experiment. The build
 *   runs it (process-classes) with the templates of {@code src/main/templates}, so the modules are
 *   part of the plugin's jar. JMustache is only needed at build time.
 *
 * Usage: {@code ProblemModuleGenerator <template folder> <output folder>}. The output folder is
 *   the folder of the package {@code de.evoal.benchmark.coco.bbob}.
 */
public final class ProblemModuleGenerator {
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

    /**
     * @return the template in the file
     */
    private static Template compile(final Mustache.Compiler compiler, final Path file) throws IOException {
        final String text = Files.readString(file, StandardCharsets.UTF_8);

        return compiler.compile(text);
    }

    /**
     * @return the values of the templates for the dimension
     */
    private static Map<String, Object> context(final int dimension) {
        final String lowerBound = Double.toString(-BOUND);
        final String upperBound = Double.toString(BOUND);
        final List<Integer> variables = IntStream.range(0, dimension).boxed().toList();
        final List<String> searchLines = searchLines(dimension);

        final Map<String, Object> context = new HashMap<>();
        context.put("dimension", dimension);
        context.put("lastIndex", dimension - 1);
        context.put("lowerBound", lowerBound);
        context.put("upperBound", upperBound);
        context.put("variables", variables);
        context.put("searchLines", searchLines);

        return context;
    }

    /**
     * Writes the DDL and OL modules of all dimensions into the output folder.
     */
    public static void generate(final Path templates, final Path output) throws IOException {
        final Mustache.Compiler compiler = Mustache.compiler().escapeHTML(false);
        final Path ddlTemplate = templates.resolve("bbob-dimension.ddl.mustache");
        final Path olTemplate = templates.resolve("bbob-dimension.ol.mustache");
        final Template ddl = compile(compiler, ddlTemplate);
        final Template ol = compile(compiler, olTemplate);

        Files.createDirectories(output);
        for(final int dimension : CocoSuites.DIMENSIONS) {
            final Map<String, Object> context = context(dimension);
            final Path ddlFile = output.resolve("d" + dimension + ".ddl");
            final Path olFile = output.resolve("d" + dimension + ".ol");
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
            final String line = IntStream.range(start, end)
                                         .mapToObj(i -> "data 'x:" + i + "'")
                                         .collect(Collectors.joining(", "));
            lines.add(end < dimension ? line + "," : line);
        }
        return lines;
    }
}
