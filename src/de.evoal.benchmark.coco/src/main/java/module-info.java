module de.evoal.benchmark.coco {
    requires jakarta.inject;

    requires lombok;
    requires org.slf4j;

    requires org.eclipse.emf.common;
    requires org.eclipse.emf.ecore;
    requires org.eclipse.xtext;

    requires de.evoal.core.main;
    requires deltaspike.cdictrl.api;

    requires de.evoal.benchmark.coco.binding;
    requires de.evoal.languages.model.base;
    requires de.evoal.optimisation.api;
    requires jakarta.cdi;

    opens de.evoal.benchmark.coco;
    opens de.evoal.benchmark.coco.cdi to weld.core.impl;
    opens de.evoal.benchmark.coco.fitness to weld.core.impl;
    opens de.evoal.benchmark.coco.main to weld.core.impl;
}