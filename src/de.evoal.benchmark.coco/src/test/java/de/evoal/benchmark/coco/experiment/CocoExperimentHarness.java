package de.evoal.benchmark.coco.experiment;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import jakarta.inject.Provider;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.core.api.board.Blackboard;
import de.evoal.models.core.ecore.Space;
import de.evoal.optimisation.api.run.SearchRunner;

import de.evoal.benchmark.coco.main.CocoExperimentState;

/**
 * Creates the COCO experiment for the integration tests that run it in the process with COCO's C
 *   code and a runner of the test: the experiment gets its collaborators by reflection instead of
 *   CDI, so a test decides what the runs do.
 * <p>
 * The runners set up no configuration, so these tests need no {@code EVOAL_LANG_HOME}.
 */
final class CocoExperimentHarness {
    private CocoExperimentHarness() {
    }

    /**
     * Creates the experiment with its collaborators.
     *
     * @param entries the entries of the blackboard
     * @param state the state of the experiment, which the runner reads
     * @param runner the runner of the runs
     * @param searchSpace the search space of the configuration that the runner set up last
     * @return the experiment
     * @throws Exception if setting a collaborator fails
     */
    static CocoExperiment createExperiment(final Map<String, Object> entries, final CocoExperimentState state,
                                           final SearchRunner runner, final Provider<Space> searchSpace)
            throws Exception {
        final ParameterBoard board = new ParameterBoard(entries);

        final CocoExperiment experiment = new CocoExperiment();
        inject(experiment, "board", board);
        inject(experiment, "runner", runner);
        inject(experiment, "searchSpace", searchSpace);
        inject(experiment, "state", state);

        return experiment;
    }

    /**
     * Deletes the folder or file with its content, if it exists.
     *
     * @param folder the folder
     * @throws IOException if deleting fails
     */
    static void deleteFolder(final Path folder) throws IOException {
        if(!Files.exists(folder)) {
            return;
        }

        try(Stream<Path> paths = Files.walk(folder)) {
            final List<Path> deepestFirst = paths.sorted(Comparator.reverseOrder())
                                                 .toList();
            for(final Path path : deepestFirst) {
                Files.delete(path);
            }
        }
    }

    private static void inject(final CocoExperiment experiment, final String fieldName, final Object value)
            throws Exception {
        final Field field = CocoExperiment.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(experiment, value);
    }

    /**
     * @param dimension the dimension
     * @return a search space with the double features x:0 to x:(dimension - 1)
     */
    static Space searchSpace(final int dimension) {
        final EClass candidate = EcoreFactory.eINSTANCE.createEClass();
        candidate.setName("candidate");
        for(int i = 0; i < dimension; i++) {
            final EAttribute variable = EcoreFactory.eINSTANCE.createEAttribute();
            variable.setName("x:" + i);
            variable.setEType(EcorePackage.Literals.EDOUBLE);
            candidate.getEStructuralFeatures().add(variable);
        }

        return new Space(candidate);
    }

    /**
     * A blackboard with fixed entries, without CDI.
     */
    private static final class ParameterBoard extends Blackboard {
        private final Map<String, Object> entries;

        private ParameterBoard(final Map<String, Object> entries) {
            this.entries = entries;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T get(final String entry) {
            final T value = (T) entries.get(entry);
            if(value == null) {
                throw new IllegalStateException("Value of " + entry + " is null.");
            }

            return value;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T getOrNull(final String entry) {
            return (T) entries.get(entry);
        }
    }
}
