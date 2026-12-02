package de.evoal.benchmark.coco.experiment;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.benchmark.coco.binding.Problem;
import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.ScopeControl;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;
import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.run.RunParameters;
import de.evoal.optimisation.api.run.SearchRunner;

import de.evoal.benchmark.coco.main.CocoExperimentState;

/**
 * Runs the COCO experiment with COCO's C code and a run that fails after some evaluations, and
 *   checks that the experiment finalises the suite and the observer: COCO writes the entry of the
 *   problem ({@code instance:evaluations|...}) into its info file only when the problem is freed.
 *   The experiment gets its collaborators by reflection instead of CDI, so the failure happens at
 *   a known point. COCO writes into {@code exdata} of the working folder, which failsafe sets to
 *   a folder below {@code target}.
 */
public class CocoExperimentCleanUpIT {
    private static final int DIMENSION = 2;

    private static final int EVALUATIONS = 7;

    private static final String FAILURE_MESSAGE = "the run fails after " + EVALUATIONS + " evaluations";

    private static final String RESULT_FOLDER = "clean-up-test";

    private static void deleteFolder(final Path folder) throws IOException {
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
     * @return a search space with the double features x:0 to x:(dimension - 1).
     */
    private static Space searchSpace(final int dimension) {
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

    @Nested
    @DisplayName("given a run that fails after " + EVALUATIONS + " evaluations")
    class FailingRun {
        @Test
        public void problemOfTheFailedRunHasItsData() throws Exception {
            // given
            final Path data = Path.of(CocoObservers.DATA_FOLDER, RESULT_FOLDER);
            deleteFolder(data);

            final Map<String, Object> entries = Map.of(
                    CocoBlackboardEntries.CONFIGURATIONS, "d2.ol",
                    CocoBlackboardEntries.RESULT_FOLDER, RESULT_FOLDER,
                    CocoBlackboardEntries.SUITE_INSTANCE, "instances: 1",
                    CocoBlackboardEntries.SUITE_OPTIONS, "function_indices: 1",
                    OptimisationBlackboardEntries.EVALUATION_OUTPUT_FOLDER, "output");
            final ParameterBoard board = new ParameterBoard(entries);
            final CocoExperimentState state = new CocoExperimentState();
            final FailingRunner runner = new FailingRunner(state);
            final Space searchSpace = searchSpace(DIMENSION);
            final Provider<Space> searchSpaceProvider = () -> searchSpace;

            final CocoExperiment experiment = new CocoExperiment();
            inject(experiment, "board", board);
            inject(experiment, "runner", runner);
            inject(experiment, "searchSpace", searchSpaceProvider);
            inject(experiment, "state", state);

            // when
            final IllegalStateException failure = Assertions.assertThrows(IllegalStateException.class, experiment::run);

            // then
            final Throwable cause = failure.getCause();
            final String causeMessage = cause.getMessage();
            Assertions.assertEquals(FAILURE_MESSAGE, causeMessage);

            final Path info = data.resolve("bbobexp_f1_i1.info");
            final boolean infoExists = Files.isRegularFile(info);
            Assertions.assertTrue(infoExists, "COCO's info file " + info.toAbsolutePath());

            final String text = Files.readString(info, StandardCharsets.UTF_8);
            final boolean hasDimension = text.contains("DIM = " + DIMENSION);
            Assertions.assertTrue(hasDimension, text);
            final boolean hasEntry = text.contains("1:" + EVALUATIONS + "|");
            Assertions.assertTrue(hasEntry, "the entry of instance 1 with its evaluations:\n" + text);
        }
    }

    /**
     * A runner whose runs evaluate the current problem of the experiment {@value #EVALUATIONS}
     *   times and then fail.
     */
    private static final class FailingRunner extends SearchRunner {
        private final CocoExperimentState state;

        private FailingRunner(final CocoExperimentState state) {
            this.state = state;
        }

        @Override
        public <X extends Throwable> void evaluate(final File outputFolder, final ScopeControl.Body<X> body) throws X {
            body.run();
        }

        @Override
        public void run(final OptimisationModule configuration, final RunParameters parameters) {
            final Problem problem = state.current()
                                         .orElseThrow();
            state.markProblemUsed();

            final double[] x = new double[DIMENSION];
            for(int i = 0; i < EVALUATIONS; i++) {
                x[0] = i;
                problem.evaluateFunction(x);
            }

            throw new IllegalStateException(FAILURE_MESSAGE);
        }

        @Override
        public OptimisationModule setUp(final String configurationFile) {
            return null;
        }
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
