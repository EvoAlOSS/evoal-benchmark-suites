package de.evoal.benchmark.coco.main;

import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;

import de.evoal.benchmark.coco.binding.Problem;

/**
 * The problem that the COCO experiment currently runs, observed by COCO. The experiment sets it
 *   before it runs the algorithm configuration for the problem, and 'coco-experiment-problem'
 *   evaluates it. The state also records whether 'coco-experiment-problem' was used for the
 *   current configuration, since COCO records no evaluations otherwise.
 */
@ApplicationScoped
public class CocoExperimentState {
    private Problem current;

    private boolean problemUsed;

    /**
     * @return the problem that the experiment currently runs, if an experiment runs.
     */
    public Optional<Problem> current() {
        return Optional.ofNullable(current);
    }

    /**
     * @return whether 'coco-experiment-problem' was used since the configuration started.
     */
    public boolean isProblemUsed() {
        return problemUsed;
    }

    /**
     * Records that 'coco-experiment-problem' evaluates the current problem.
     */
    public void markProblemUsed() {
        problemUsed = true;
    }

    /**
     * @param problem the problem of the next run, or {@code null} after the last run.
     */
    public void setCurrent(final Problem problem) {
        current = problem;
    }

    /**
     * Starts a configuration of the experiment: 'coco-experiment-problem' was not used yet.
     */
    public void startConfiguration() {
        problemUsed = false;
    }
}
