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
     * The algorithm configurations, one per dimension.
     */
    @Commandline(main = "coco-experiment", name = "coco:configurations",
                 doc = "The OL files of the experiment, separated by commas: one algorithm configuration per dimension, for the problem of the "
                       + "dimension (e.g. de.evoal.benchmark.coco.bbob.d10.'bbob-d10'); the experiment runs it for every problem of the suite in "
                       + "that dimension.")
    public static final String CONFIGURATIONS = "coco:configurations";

    /**
     * The result folder of COCO's observer.
     */
    @Commandline(main = "coco-experiment", name = "coco:result-folder",
                 doc = "The folder below exdata/ into which COCO writes the data of the experiment for cocopp (default: evoal; COCO appends "
                       + "_001, _002, ... if the folder exists).")
    public static final String RESULT_FOLDER = "coco:result-folder";

    /**
     * The algorithm name in COCO's data.
     */
    @Commandline(main = "coco-experiment", name = "coco:algorithm-name",
                 doc = "The name of the algorithm in COCO's data and in cocopp's figures (default: EvoAl).")
    public static final String ALGORITHM_NAME = "coco:algorithm-name";

    /**
     * The algorithm description in COCO's data.
     */
    @Commandline(main = "coco-experiment", name = "coco:algorithm-info",
                 doc = "A description of the algorithm in COCO's data (default: empty).")
    public static final String ALGORITHM_INFO = "coco:algorithm-info";

    /**
     * The COCO suite.
     */
    @Commandline(main = "coco-experiment", name = "coco:suite", doc = "The COCO suite (default: bbob).")
    public static final String SUITE = "coco:suite";

    /**
     * The instances of the suite.
     */
    @Commandline(main = "coco-experiment", name = "coco:suite-instance",
                 doc = "COCO's suite instance, e.g. 'year: 2009' or 'instances: 1-15' (default: COCO's default).")
    public static final String SUITE_INSTANCE = "coco:suite-instance";

    /**
     * Further options of the suite.
     */
    @Commandline(main = "coco-experiment", name = "coco:suite-options",
                 doc = "Further options of COCO's suite, e.g. 'function_indices: 1-5 instance_indices: 1-3' (default: none); the experiment "
                       + "sets the dimension of every configuration.")
    public static final String SUITE_OPTIONS = "coco:suite-options";

    private CocoBlackboardEntries() {
    }
}
