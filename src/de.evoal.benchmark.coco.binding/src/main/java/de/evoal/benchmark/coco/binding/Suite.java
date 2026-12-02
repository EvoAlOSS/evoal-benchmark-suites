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
    private volatile boolean closed;

    /**
     * The problem the suite handed out last through {@link #nextProblem(Observer)}, which belongs to
     *   the suite, or {@code null}.
     */
    private Problem currentProblem;

    private final String name;

    /**
     * The pointer to the coco_suite_t object.
     */
    private final long pointer;

    /**
     * Creates the suite. See http://numbbo.github.io/coco-doc/C/#suite-parameters for the suites,
     *   their instances and their options.
     *
     * @param suiteName the name of the suite, e.g. {@code bbob}
     * @param suiteInstance the instances of the suite, e.g. {@code instances: 1-15}
     * @param suiteOptions the options of the suite, e.g. {@code dimensions: 2,3}
     * @throws Exception if COCO cannot create the suite (it returns no suite, e.g. for
     *   'dimensions' with other characters than digits and commas, such as 'dimensions: 2-5')
     */
    public Suite(final String suiteName, final String suiteInstance, final String suiteOptions) throws Exception {
        final long suitePointer;
        try {
            suitePointer = CocoJNI.evoalGetSuite(suiteName, suiteInstance, suiteOptions);
        } catch(final Exception e) {
            throw new Exception("Suite constructor failed.", e);
        }
        if(suitePointer == 0) {
            throw new Exception("COCO cannot create the suite '" + suiteName + "' with the instance '" + suiteInstance
                    + "' and the options '" + suiteOptions + "'.");
        }
        pointer = suitePointer;
        name = suiteName;
    }

    /**
     * Frees the suite and the problem it handed out last, and marks both closed. Closing a closed
     *   suite does nothing.
     */
    @Override
    public synchronized void close() {
        if(closed) {
            return;
        }
        closed = true;
        if(currentProblem != null) {
            currentProblem.markFreedBySuite();
            currentProblem = null;
        }
        CocoJNI.cocoFinalizeSuite(pointer);
    }

    /**
     * Finalises the suite: {@link #close()}.
     *
     * @throws Exception if closing the suite fails
     */
    public void finalizeSuite() throws Exception {
        try {
            close();
        } catch(final Exception e) {
            throw new Exception("Suite finalization failed.", e);
        }
    }

    /**
     * @return the name of the suite
     */
    public String getName() {
        return name;
    }

    /**
     * @return the number of problems of the suite
     * @throws Exception if COCO cannot return the number
     */
    public long getNumberOfProblems() throws Exception {
        final long suitePointer = getPointer();
        try {
            return CocoJNI.cocoSuiteGetNumberOfProblems(suitePointer);
        } catch(final Exception e) {
            throw new Exception("Fetching of problem failed.", e);
        }
    }

    /**
     * @return the pointer of the coco_suite_t object
     * @throws IllegalStateException if the suite is closed
     */
    public long getPointer() {
        if(closed) {
            throw new IllegalStateException("The COCO suite '" + name + "' is closed.");
        }
        return pointer;
    }

    /**
     * Returns the (unobserved) problem of the suite with the given function, dimension and instance.
     *   The problem belongs to the caller, who closes it before the suite.
     *
     * @param function the number of the function
     * @param dimension the dimension
     * @param instance the number of the instance
     * @return the problem, or null when the suite has no such problem
     * @throws Exception if fetching the problem fails
     */
    public Problem getProblemByFuncDimInst(final long function, final long dimension, final long instance)
            throws Exception {
        final long suitePointer = getPointer();
        try {
            final long problemPointer = CocoJNI.cocoSuiteGetProblemByFuncDimInst(suitePointer, function, dimension,
                                                                                 instance);
            if(problemPointer == 0) {
                return null;
            }
            return new Problem(problemPointer, true);
        } catch(final Exception e) {
            throw new Exception("Fetching of problem failed.", e);
        }
    }

    /**
     * @return whether the suite is closed
     */
    public boolean isClosed() {
        return closed;
    }

    /**
     * Returns the next problem of the suite, observed by the observer. COCO frees the problem the
     *   suite handed out before, so its wrapper is closed. At the end of the suite, COCO keeps the
     *   current problem until the suite is closed, and the result is {@code null}.
     *
     * @param observer the observer of the problem
     * @return the next problem, which belongs to the suite, or {@code null} at the end of the suite
     * @throws Exception if COCO cannot create the problem's wrapper
     */
    synchronized Problem nextProblem(final Observer observer) throws Exception {
        final long suitePointer = getPointer();
        final long observerPointer = observer.getPointer();
        final long problemPointer = CocoJNI.cocoSuiteGetNextProblem(suitePointer, observerPointer);
        if(problemPointer == 0) {
            return null;
        }
        if(currentProblem != null) {
            currentProblem.markFreedBySuite();
        }
        currentProblem = new Problem(problemPointer, false);

        return currentProblem;
    }

    /**
     * @return the name of the suite
     */
    @Override
    public String toString() {
        return getName();
    }
}
