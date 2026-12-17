package de.evoal.benchmark.coco.experiment;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

import de.evoal.core.api.board.BlackboardEntries;
import de.evoal.core.api.cdi.Commandline;

/**
 * The parameters of the COCO experiment ({@code -Bcoco:...}).
 */
@ApplicationScoped
@Named("coco-entries")
public class CocoBlackboardEntries implements BlackboardEntries {
    /**
     * The algorithm description in COCO's data.
     */
    @Commandline(main = "coco-experiment", name = "coco:algorithm-info",
                 doc = "A description of the algorithm in COCO's data, without '\"', ':', line breaks and the keys "
                       + "of COCO's observer options, e.g. precision_x (default: empty).")
    public static final String ALGORITHM_INFO = "coco:algorithm-info";

    /**
     * The algorithm name in COCO's data.
     */
    @Commandline(main = "coco-experiment", name = "coco:algorithm-name",
                 doc = "The name of the algorithm in COCO's data and in cocopp's figures, without '\"', ':', line "
                       + "breaks and the keys of COCO's observer options, e.g. precision_x (default: EvoAl).")
    public static final String ALGORITHM_NAME = "coco:algorithm-name";

    /**
     * The algorithm configurations, one per dimension.
     */
    @Commandline(main = "coco-experiment", name = "coco:configurations",
                 doc = "The OL files of the experiment, separated by commas: one algorithm configuration per "
                       + "dimension, for the problem of the dimension (e.g. "
                       + "de.evoal.benchmark.coco.bbob.d10.'bbob-d10'). The experiment runs it for every problem "
                       + "of the suite in that dimension.")
    public static final String CONFIGURATIONS = "coco:configurations";

    /**
     * The result folder of COCO's observer.
     */
    @Commandline(main = "coco-experiment", name = "coco:result-folder",
                 doc = "The folder below exdata/ into which COCO writes the data of the experiment for cocopp, a "
                       + "name of at most 187 letters, digits, '.', '_' and '-' without the keys of COCO's observer "
                       + "options, e.g. result_folder (default: evoal). COCO appends -0001, -0002, ... if the folder "
                       + "exists.")
    public static final String RESULT_FOLDER = "coco:result-folder";

    /**
     * The COCO suite.
     */
    @Commandline(main = "coco-experiment", name = "coco:suite",
                 doc = "The COCO suite, only bbob is supported (default: bbob).")
    public static final String SUITE = "coco:suite";

    /**
     * The instances of the suite.
     */
    @Commandline(main = "coco-experiment", name = "coco:suite-instance",
                 doc = "COCO's suite instance: 'year: <year>' from 2009, e.g. 'year: 2009', or "
                       + "'instances: <numbers>' with fewer than 1000 numbers from 1 to 999, e.g. 'instances: 1-15', "
                       + "at most 219 characters (default: COCO's default).")
    public static final String SUITE_INSTANCE = "coco:suite-instance";

    /**
     * Further options of the suite.
     */
    @Commandline(main = "coco-experiment", name = "coco:suite-options",
                 doc = "Further options of COCO's suite: 'function_indices: <numbers>' and "
                       + "'instance_indices: <numbers>', each with fewer than 1000 numbers, e.g. "
                       + "'function_indices: 1-5 instance_indices: 1-3', at most 204 characters without the spaces "
                       + "around them (default: none). The experiment sets the dimension of every configuration.")
    public static final String SUITE_OPTIONS = "coco:suite-options";

    private CocoBlackboardEntries() {
    }
}
