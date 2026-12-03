package de.evoal.benchmark.coco.main;

import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.benchmark.coco.binding.Problem;
import de.evoal.benchmark.coco.binding.Suite;
import de.evoal.core.api.cdi.ScopeControl;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;

/**
 * The optimisation function 'coco-function': evaluates a problem of a COCO suite, given by its
 *   function and instance. Its dimension is the number of search features, which are the variables
 *   x_1 to x_D in the order of the problem's {@code search for}. The problem is not observed.
 * <p>
 * The function's COCO suite and problem live in native memory. EvoAl creates the function once per
 *   run and never destroys it, so the function registers them with the run-scoped
 *   {@link CocoNativeObjects}, which frees them at the end of the run (the problem first). The
 *   function therefore has to be created in a run.
 */
@Dependent
@Named("de.evoal.benchmark.coco.optimisation.coco-function")
@Slf4j
public class CocoFunction extends OptimisationFunctionImpl {
    @Inject
    private AttributeHelper attributes;

    @Inject
    private CocoNativeObjects nativeObjects;

    private EStructuralFeature objective;

    @Inject @Named("optimisation-space")
    private Space optimisationSpace;

    private Problem problem;

    @Inject
    private ScopeControl scopes;

    @Inject @Named("search-space")
    private Space searchSpace;

    private List<EStructuralFeature> variables;

    @Override
    public TypedEObject evaluate(final TypedEObject candidate) {
        return CocoProblems.evaluate(problem, candidate, variables, objective, optimisationSpace);
    }

    @Override
    public OptimisationFunction init(final EObject config) {
        final String suiteName = attributes.lookup(config, "suite");
        final int function = attributes.<Number>lookup(config, "function").intValue();
        final int instance = attributes.<Number>lookup(config, "instance").intValue();

        variables = List.copyOf(searchSpace);
        objective = CocoProblems.singleObjective(optimisationSpace);

        final int dimension = variables.size();
        // COCO fails for other suites and dimensions with its own message
        CocoSuites.checkSuite("'suite' of 'coco-function'", suiteName);
        CocoSuites.checkDimension(dimension, "the number of search features of the problem");
        if(!scopes.isRunActive()) {
            throw new IllegalStateException("'coco-function' frees its COCO problem at the end of the run, "
                    + "so it has to be created in a run.");
        }

        try {
            // registered before the problem, so it is closed after it
            final String options = "dimensions: " + dimension + " function_indices: " + function;
            final Suite suite = nativeObjects.register(new Suite(suiteName, "instances: " + instance, options));
            problem = suite.getProblemByFuncDimInst(function, dimension, instance);
            if(problem != null) {
                nativeObjects.register(problem);
            }
        } catch(final Exception e) {
            throw new IllegalStateException("Cannot create the COCO suite '" + suiteName + "'.", e);
        }
        if(problem == null) {
            throw new IllegalStateException("The COCO suite '" + suiteName + "' has no function " + function
                    + " with instance " + instance + " in dimension " + dimension
                    + ". BBOB has the functions 1 to 24.");
        }

        log.info("Using COCO problem {} ({}) as optimisation function", problem.getId(), problem.getName());
        return this;
    }

    /**
     * {@inheritDoc}
     * <p>
     * COCO's C code is not known to be thread-safe (it counts evaluations, e.g.), so EvoAl
     *   evaluates the problem one candidate after another.
     */
    @Override
    public boolean isThreadSafe() {
        return false;
    }
}
