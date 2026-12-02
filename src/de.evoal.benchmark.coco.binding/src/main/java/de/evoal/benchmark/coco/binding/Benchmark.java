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

	private Suite suite;
	private Observer observer;

	/**
	 * Constructor
	 */
	public Benchmark(Suite suite, Observer observer) {
		this.suite = suite;
		this.observer = observer;
		observer.observe(suite);
	}

	/**
	 * Function that returns the next problem in the suite. When it comes to the end of the suite,
	 * it returns null. The problem belongs to the suite: fetching the next problem or closing the
	 * suite frees it and closes its wrapper.
	 * @return the next problem in the suite or null when there is no next problem
	 * @throws Exception
	 */
	public Problem getNextProblem() throws Exception {
		try {
			return suite.nextProblem(observer);
		} catch (Exception e) {
			throw new Exception("Fetching of next problem failed.", e);
		}
	}

	/**
	 * Finalizes the suite and then the observer. This method needs to be explicitly called in order
	 * to log the last results. The suite is finalized first: freeing it frees its last problem,
	 * whose logger writes into the observer's data.
	 * @throws Exception
	 */
	public void finalizeBenchmark() throws Exception {
		try {
			suite.finalizeSuite();
			observer.finalizeObserver();
		} catch (Exception e) {
			throw new Exception("Benchmark finalization failed.", e);
		}
	}
}
