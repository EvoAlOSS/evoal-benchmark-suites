/**
 * The BBOB functions of the COCO platform as optimisation functions of EvoAl ('coco-function',
 *   'coco-experiment-problem') and the problem modules of the BBOB dimensions.
 */
module de.evoal.benchmark.coco {
    // declare dependencies to EvoAl
    requires de.evoal.core.main;
    requires de.evoal.languages.models;
    requires de.evoal.optimisation.api;

    // COCO
    requires de.evoal.benchmark.coco.binding;

    // CDI related dependencies
    requires jakarta.inject;
    requires jakarta.cdi;
    requires jakarta.annotation;

    // EMF, the models of EvoAl's configurations
    requires org.eclipse.emf.ecore;

    // logging
    requires org.slf4j;
    requires static lombok;

    // template engine of the problem-module generator, only needed at build time
    requires static com.samskivert.jmustache;

    // the DL file
    opens de.evoal.benchmark.coco;
    // the generated problem modules
    opens de.evoal.benchmark.coco.bbob;
    // CDI creates the optimisation functions and the experiment by reflection
    opens de.evoal.benchmark.coco.main to weld.core.impl;
    opens de.evoal.benchmark.coco.experiment to weld.core.impl;
}
