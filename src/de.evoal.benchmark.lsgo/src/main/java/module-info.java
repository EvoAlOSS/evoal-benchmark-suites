/**
 * The 15 benchmark functions of the CEC 2013 special session on large-scale global optimisation
 *   (LSGO) as an optimisation function of EvoAl ('lsgo-function').
 */
module de.evoal.benchmark.lsgo {
    // declare dependencies to EvoAl
    requires de.evoal.core.main;
    requires de.evoal.languages.models;
    requires de.evoal.optimisation.api;

    // CDI related dependencies
    requires jakarta.inject;
    requires jakarta.cdi;

    // EMF, the models of EvoAl's configurations
    requires org.eclipse.emf.ecore;

    // logging
    requires org.slf4j;
    requires static lombok;

    // template engine of the problem-module generator, only needed at build time
    requires static com.samskivert.jmustache;

    // exports
    exports de.evoal.benchmark.lsgo.functions;

    // the DL file and the data of the functions
    opens de.evoal.benchmark.lsgo;
    // CDI creates the optimisation function by reflection
    opens de.evoal.benchmark.lsgo.main to weld.core.impl;
}
