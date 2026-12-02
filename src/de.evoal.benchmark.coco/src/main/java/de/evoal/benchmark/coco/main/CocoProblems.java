package de.evoal.benchmark.coco.main;

import java.util.List;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.benchmark.coco.binding.Problem;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * Evaluation of a COCO problem for the optimisation functions of the plugin.
 */
final class CocoProblems {
    private CocoProblems() {
    }

    /**
     * @return the value of the COCO problem at the search features of the candidate (x_1 to x_D).
     */
    static TypedEObject evaluate(final Problem problem,
                                 final TypedEObject candidate,
                                 final List<EStructuralFeature> variables,
                                 final EStructuralFeature objective,
                                 final Space optimisationSpace) {
        final double[] x = new double[variables.size()];
        for(int i = 0; i < x.length; i++) {
            final EStructuralFeature variable = variables.get(i);
            x[i] = candidate.eGetAsNumber(variable).doubleValue();
        }

        final double value = problem.evaluateFunction(x)[0];
        final TypedEObject result = optimisationSpace.newEObject();
        result.eSet(objective, value);

        return result;
    }

    /**
     * @return the single objective of the optimisation space.
     * @throws IllegalStateException if the problem has another number of objectives
     */
    static EStructuralFeature singleObjective(final Space optimisationSpace) {
        if(optimisationSpace.size() != 1) {
            throw new IllegalStateException("A COCO problem of a single-objective suite has one objective, but the "
                    + "problem has " + optimisationSpace.size() + ".");
        }
        return optimisationSpace.iterator().next();
    }
}
