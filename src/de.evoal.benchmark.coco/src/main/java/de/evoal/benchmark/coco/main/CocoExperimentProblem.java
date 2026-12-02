package de.evoal.benchmark.coco.main;

import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.benchmark.coco.binding.Problem;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;

/**
 * The optimisation function 'coco-experiment-problem': evaluates the problem that the COCO
 *   experiment currently runs ({@link CocoExperimentState}), observed by COCO. The search features
 *   are the variables x_1 to x_D in the order of the problem's {@code search for}.
 */
@Dependent
@Named("de.evoal.benchmark.coco.optimisation.coco-experiment-problem")
public class CocoExperimentProblem extends OptimisationFunctionImpl {

    @Inject
    private CocoExperimentState state;

    @Inject @Named("search-space")
    private Space searchSpace;

    @Inject @Named("optimisation-space")
    private Space optimisationSpace;

    private Problem problem;

    private List<EStructuralFeature> variables;

    private EStructuralFeature objective;

    @Override
    public OptimisationFunction init(final EObject config) {
        problem = state.current().orElseThrow(() -> new IllegalStateException(
                "'coco-experiment-problem' evaluates the problem of a COCO experiment. Run the configuration with the "
                        + "experiment (-Bcore:main=coco-experiment, bin/evoal-coco-experiment.sh)."));
        state.markProblemUsed();

        variables = List.copyOf(searchSpace);
        if (variables.size() != problem.getDimension()) {
            throw new IllegalStateException("The COCO problem " + problem.getId() + " has " + problem.getDimension()
                    + " variables, but the problem searches for " + variables.size() + " features.");
        }
        objective = CocoProblems.singleObjective(optimisationSpace);

        return this;
    }

    @Override
    public TypedEObject evaluate(final TypedEObject candidate) {
        return CocoProblems.evaluate(problem, candidate, variables, objective, optimisationSpace);
    }

    /**
     * {@inheritDoc}
     * <p>
     * COCO's C code is not known to be thread-safe (its observer writes the evaluations, e.g.), so
     *   EvoAl evaluates the problem one candidate after another.
     */
    @Override
    public boolean isThreadSafe() {
        return false;
    }
}
