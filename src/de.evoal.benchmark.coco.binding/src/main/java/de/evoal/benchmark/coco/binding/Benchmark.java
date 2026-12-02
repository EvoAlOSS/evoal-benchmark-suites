package de.evoal.benchmark.coco.binding;

/**
 * The benchmark contains a suite and an observer and is able to return the next problem.
 * <p>
 * The benchmark is not {@link AutoCloseable}: several benchmarks can share one observer (e.g. one
 *   benchmark per suite of an experiment), so closing a benchmark must not free it. Close the
 *   suite of each benchmark, then the observer, or call {@link #finalizeBenchmark()} for a
 *   benchmark that is the only one with its observer.
 */
public class Benchmark {
    private final Observer observer;

    private final Suite suite;

    /**
     * Creates the benchmark of the suite, whose problems the observer observes.
     *
     * @param suite the suite of the problems
     * @param observer the observer that writes the data of the problems
     */
    public Benchmark(final Suite suite, final Observer observer) {
        this.suite = suite;
        this.observer = observer;
        observer.observe(suite);
    }

    /**
     * Finalises the suite and then the observer. This method needs to be called explicitly to log
     *   the last results. The suite is finalised first: freeing it frees its last problem, whose
     *   logger writes into the observer's data.
     *
     * @throws Exception if finalising the suite or the observer fails
     */
    public void finalizeBenchmark() throws Exception {
        try {
            suite.finalizeSuite();
            observer.finalizeObserver();
        } catch(final Exception e) {
            throw new Exception("Benchmark finalization failed.", e);
        }
    }

    /**
     * Returns the next problem of the suite, or null at the end of the suite. The problem belongs
     *   to the suite: fetching the next problem or closing the suite frees it and closes its
     *   wrapper.
     *
     * @return the next problem of the suite, or null when there is no next problem
     * @throws Exception if fetching the problem fails
     */
    public Problem getNextProblem() throws Exception {
        try {
            return suite.nextProblem(observer);
        } catch(final Exception e) {
            throw new Exception("Fetching of next problem failed.", e);
        }
    }
}
