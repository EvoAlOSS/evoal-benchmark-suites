package de.evoal.benchmark.lsgo.main;

import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;

import de.evoal.benchmark.lsgo.functions.LsgoFunction;

/**
 * The optimisation function 'lsgo-function': evaluates a function of the CEC 2013 LSGO benchmark
 *   with the search features of the problem as the variables x_1 to x_D, in the order of the
 *   problem's {@code search for}, and writes the value into the single objective.
 */
@Dependent
@Named("de.evoal.benchmark.lsgo.optimisation.lsgo-function")
@Slf4j
public class LsgoOptimisationFunction extends OptimisationFunctionImpl {
    @Inject
    private AttributeHelper attributes;

    private LsgoFunction function;

    private EStructuralFeature objective;

    @Inject @Named("optimisation-space")
    private Space optimisationSpace;

    @Inject @Named("search-space")
    private Space searchSpace;

    /**
     * The search features in the order of the variables x_1 to x_D.
     */
    private List<EStructuralFeature> variables;

    @Override
    public TypedEObject evaluate(final TypedEObject candidate) {
        final double[] x = new double[variables.size()];
        for(int i = 0; i < x.length; i++) {
            final EStructuralFeature variable = variables.get(i);
            x[i] = candidate.eGetAsNumber(variable).doubleValue();
        }

        final double value = function.value(x);
        final TypedEObject result = optimisationSpace.newEObject();
        result.eSet(objective, value);

        return result;
    }

    @Override
    public OptimisationFunction init(final EObject config) {
        final int number = attributes.<Number>lookup(config, "function").intValue();
        function = LsgoFunction.of(number);

        variables = List.copyOf(searchSpace);
        if(variables.size() != function.dimension()) {
            throw new IllegalStateException("LSGO function f" + number + " has " + function.dimension()
                    + " variables, but the problem searches for " + variables.size() + " features.");
        }

        if(optimisationSpace.size() != 1) {
            throw new IllegalStateException("LSGO function f" + number + " has one objective, but the problem has "
                    + optimisationSpace.size() + ".");
        }
        objective = optimisationSpace.iterator().next();

        log.info("Using CEC 2013 LSGO function f{} with {} variables as optimisation function", number,
                 function.dimension());

        return this;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The function and the features are set in {@link #init} and only read by {@link #evaluate}.
     *   The function itself is immutable.
     */
    @Override
    public boolean isThreadSafe() {
        return true;
    }
}
