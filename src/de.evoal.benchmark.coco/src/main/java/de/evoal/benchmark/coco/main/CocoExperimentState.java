package de.evoal.benchmark.coco.main;

import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;

import de.evoal.benchmark.coco.binding.Problem;

/**
 * The problem that the COCO experiment currently runs, observed by COCO. The experiment sets it
 *   before it runs the algorithm configuration for the problem; 'coco-experiment-problem'
 *   evaluates it.
 */
@ApplicationScoped
public class CocoExperimentState {
    private Problem current;

    /**
     * @param problem the problem of the next run, or {@code null} after the last run.
     */
    public void setCurrent(final Problem problem) {
        this.current = problem;
    }

    /**
     * @return the problem that the experiment currently runs, if an experiment runs.
     */
    public Optional<Problem> current() {
        return Optional.ofNullable(current);
    }
}
