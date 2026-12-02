package de.evoal.benchmark.coco.main;

import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.benchmark.coco.binding.Problem;
import de.evoal.benchmark.coco.binding.Suite;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;

import lombok.extern.slf4j.Slf4j;

/**
 * The optimisation function 'coco-function': evaluates a problem of a COCO suite, given by its
 *   function and instance. Its dimension is the number of search features, which are the variables
 *   x_1 to x_D in the order of the problem's {@code search for}. The problem is not observed.
 */
@Dependent
@Named("de.evoal.benchmark.coco.optimisation.coco-function")
@Slf4j
public class CocoFunction extends OptimisationFunctionImpl {

    @Inject
    private AttributeHelper attributes;

    @Inject @Named("search-space")
    private Space searchSpace;

    @Inject @Named("optimisation-space")
    private Space optimisationSpace;

    private Problem problem;

    private List<EStructuralFeature> variables;

    private EStructuralFeature objective;

    @Override
    public OptimisationFunction init(final EObject config) {
        final String suiteName = attributes.lookup(config, "suite");
        final int function = attributes.<Number>lookup(config, "function").intValue();
        final int instance = attributes.<Number>lookup(config, "instance").intValue();

        variables = List.copyOf(searchSpace);
        objective = CocoProblems.singleObjective(optimisationSpace);

        final int dimension = variables.size();
        // COCO ends the process for other suites and dimensions
        CocoSuites.checkSuite("'suite' of 'coco-function'", suiteName);
        CocoSuites.checkDimension(dimension, "the number of search features of the problem");

        try {
            final Suite suite = new Suite(suiteName, "instances: " + instance, "dimensions: " + dimension + " function_indices: " + function);
            problem = suite.getProblemByFuncDimInst(function, dimension, instance);
        } catch (final Exception e) {
            throw new IllegalStateException("Cannot create the COCO suite '" + suiteName + "'.", e);
        }
        if (problem == null) {
            throw new IllegalStateException("The COCO suite '" + suiteName + "' has no function " + function + " with instance "
                    + instance + " in dimension " + dimension + ". BBOB has the functions 1 to 24.");
        }

        log.info("Using COCO problem {} ({}) as optimisation function", problem.getId(), problem.getName());
        return this;
    }

    @Override
    public TypedEObject evaluate(final TypedEObject candidate) {
        return CocoProblems.evaluate(problem, candidate, variables, objective, optimisationSpace);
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
