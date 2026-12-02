package de.evoal.benchmark.coco.binding;

/**
 * A COCO suite (coco_suite_t). It is freed with {@link #close()} (or {@link #finalizeSuite()}),
 *   which also frees the problem it handed out last through {@link Benchmark#getNextProblem()}. A
 *   closed suite rejects every call that would go to COCO with an {@link IllegalStateException}.
 * <p>
 * Closing order: the problems of {@link #getProblemByFuncDimInst} that the caller still holds
 *   first (they refer to their suite in COCO), then the suite, then the observer of its
 *   benchmarks. Like COCO's C code, a suite is used by one thread at a time.
 */
public class Suite implements AutoCloseable {

	private final long pointer; // Pointer to the coco_suite_t object
	private final String name;

	private volatile boolean closed;

	/**
	 * The problem the suite handed out last through {@link #nextProblem(Observer)}, which belongs to
	 *   the suite, or {@code null}.
	 */
	private Problem currentProblem;

	/**
	 * Constructs the suite from the given suiteName, suiteInstance and suiteOptions.
	 * See http://numbbo.github.io/coco-doc/C/#suite-parameters for more information on
	 * valid suite parameters.
	 * @param suiteName
	 * @param suiteInstance
	 * @param suiteOptions
	 * @throws Exception if COCO cannot create the suite (it returns no suite, e.g. for
	 *   'dimensions' with other characters than digits and commas, such as 'dimensions: 2-5')
	 */
	public Suite(String suiteName, String suiteInstance, String suiteOptions) throws Exception {
		super();
		final long suitePointer;
		try {
			suitePointer = CocoJNI.evoalGetSuite(suiteName, suiteInstance, suiteOptions);
		} catch (Exception e) {
			throw new Exception("Suite constructor failed.", e);
		}
		if (suitePointer == 0) {
			throw new Exception("COCO cannot create the suite '" + suiteName + "' with the instance '" + suiteInstance
					+ "' and the options '" + suiteOptions + "'.");
		}
		this.pointer = suitePointer;
		this.name = suiteName;
	}

	/**
	 * Returns the number of problems in the suite.
	 * @return the number of problems in the suite
	 * @throws Exception
	 */
	public long getNumberOfProblems() throws Exception {
		final long suitePointer = this.getPointer();
		try {
			return CocoJNI.cocoSuiteGetNumberOfProblems(suitePointer);
		} catch (Exception e) {
			throw new Exception("Fetching of problem failed.", e);
		}
	}

	/**
	 * Returns the (unobserved) problem in the suite with the given function, dimension and instance.
	 *   The problem belongs to the caller, who closes it before the suite.
	 * @return the corresponding problem in the suite or null when there is no such problem
	 * @throws Exception
	 */
	public Problem getProblemByFuncDimInst(long function, long dimension, long instance) throws Exception {
		final long suitePointer = this.getPointer();
		try {
			long problemPointer = CocoJNI.cocoSuiteGetProblemByFuncDimInst(suitePointer,
					function, dimension, instance);
			if (problemPointer == 0)
				return null;
			return new Problem(problemPointer, true);
		} catch (Exception e) {
			throw new Exception("Fetching of problem failed.", e);
		}
	}

	/**
	 * Returns the next problem of the suite, observed by the observer. COCO frees the problem the
	 *   suite handed out before, so its wrapper is closed. At the end of the suite, COCO keeps the
	 *   current problem until the suite is closed, and the result is {@code null}.
	 *
	 * @return the next problem, which belongs to the suite, or {@code null} at the end of the suite
	 */
	synchronized Problem nextProblem(final Observer observer) throws Exception {
		final long suitePointer = this.getPointer();
		final long observerPointer = observer.getPointer();
		final long problemPointer = CocoJNI.cocoSuiteGetNextProblem(suitePointer, observerPointer);
		if (problemPointer == 0) {
			return null;
		}
		if (this.currentProblem != null) {
			this.currentProblem.markFreedBySuite();
		}
		this.currentProblem = new Problem(problemPointer, false);
		return this.currentProblem;
	}

	/**
	 * Finalizes the suite: {@link #close()}.
	 * @throws Exception
	 */
	public void finalizeSuite() throws Exception {
		try {
			this.close();
		} catch (Exception e) {
			throw new Exception("Suite finalization failed.", e);
		}
	}

	/**
	 * Frees the suite and the problem it handed out last, and marks both closed. Closing a closed
	 *   suite does nothing.
	 */
	@Override
	public synchronized void close() {
		if (this.closed) {
			return;
		}
		this.closed = true;
		if (this.currentProblem != null) {
			this.currentProblem.markFreedBySuite();
			this.currentProblem = null;
		}
		CocoJNI.cocoFinalizeSuite(this.pointer);
	}

	/**
	 * @return whether the suite is closed
	 */
	public boolean isClosed() {
		return this.closed;
	}

	/**
	 * @return the pointer of the coco_suite_t object
	 * @throws IllegalStateException if the suite is closed
	 */
	public long getPointer() {
		if (this.closed) {
			throw new IllegalStateException("The COCO suite '" + this.name + "' is closed.");
		}
		return this.pointer;
	}

	public String getName() {
		return this.name;
	}

	/* toString method */
	@Override
	public String toString() {
		return getName();
	}
}
