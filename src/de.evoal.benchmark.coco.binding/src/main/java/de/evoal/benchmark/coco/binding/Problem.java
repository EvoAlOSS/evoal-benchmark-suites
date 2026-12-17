package de.evoal.benchmark.coco.binding;

/**
 * The problem contains some basic properties of the coco_problem_t structure that can be accessed
 *   through its getter functions.
 * <p>
 * A problem either belongs to the caller ({@link Suite#getProblemByFuncDimInst}), who frees it
 *   with {@link #close()}, or to its suite ({@link Benchmark#getNextProblem()}), which frees it
 *   itself: when the next problem is fetched or when the suite is closed. Then the problem is
 *   closed as well, and {@link #close()} of such a problem only marks it closed. A closed problem
 *   rejects every call that would go to COCO with an {@link IllegalStateException}, so no freed
 *   pointer reaches the C code. The values the problem read when it was created (id, name,
 *   dimension, bounds, index) stay readable.
 * <p>
 * A problem refers to its suite in COCO, so a problem that belongs to the caller is closed before
 *   its suite. Like COCO's C code, a problem is used by one thread at a time: closing is atomic, but a
 *   call that runs while another thread closes the problem can still reach C with the freed pointer.
 * <p>
 * Every call that goes to COCO throws a {@link CocoException} when COCO reports an error, e.g. an
 *   observer that cannot create its files in the first evaluation. The problem can be closed as
 *   usual after an error. Do not evaluate it again after an error of its observer: COCO may have
 *   left the observer's state half changed, and its data could come out wrong.
 */
public class Problem implements AutoCloseable {
    private volatile boolean closed;

    private final int dimension;

    private final String id;

    private final long index;

    private final double[] lowerBounds;

    private final String name;

    private final int numberOfConstraints;

    private final int numberOfIntegerVariables;

    private final int numberOfObjectives;

    /**
     * The observer of the problem, {@code null} for a problem without an observer.
     */
    private final Observer observer;

    /**
     * Whether the problem belongs to the caller, who frees it, or to its suite.
     */
    private final boolean ownedByCaller;

    /**
     * The pointer to the coco_problem_t object.
     */
    private final long pointer;

    private final double[] upperBounds;

    /**
     * Creates the problem of the pointer and reads its values from COCO.
     *
     * @param pointer pointer to the coco_problem_t object
     * @param ownedByCaller whether the problem belongs to the caller (true) or to its suite (false)
     * @param observer the observer of the problem, {@code null} for a problem without an observer
     * @throws Exception if COCO cannot return the values of the problem
     */
    Problem(final long pointer, final boolean ownedByCaller, final Observer observer) throws Exception {
        try {
            dimension = CocoJNI.cocoProblemGetDimension(pointer);
            numberOfObjectives = CocoJNI.cocoProblemGetNumberOfObjectives(pointer);
            numberOfConstraints = CocoJNI.cocoProblemGetNumberOfConstraints(pointer);

            lowerBounds = CocoJNI.cocoProblemGetSmallestValuesOfInterest(pointer);
            upperBounds = CocoJNI.cocoProblemGetLargestValuesOfInterest(pointer);
            numberOfIntegerVariables = CocoJNI.cocoProblemGetNumberOfIntegerVariables(pointer);

            id = CocoJNI.cocoProblemGetId(pointer);
            name = CocoJNI.cocoProblemGetName(pointer);

            index = CocoJNI.cocoProblemGetIndex(pointer);
        } catch(final Exception e) {
            throw new Exception("Problem constructor failed.", e);
        }
        this.pointer = pointer;
        this.ownedByCaller = ownedByCaller;
        this.observer = observer;
    }

    /**
     * Frees the problem if it belongs to the caller, and marks it closed. A problem that belongs to
     *   its suite is only marked closed, its suite frees it. Closing a closed problem does nothing.
     */
    @Override
    public synchronized void close() {
        if(closed) {
            return;
        }
        closed = true;
        if(ownedByCaller) {
            CocoJNI.cocoProblemFree(pointer);
        }
    }

    /**
     * Evaluates the constraints at the point x.
     *
     * @param x the point
     * @return the values of the constraints at the point x
     * @throws CocoException if COCO reports an error
     */
    public double[] evaluateConstraint(final double[] x) {
        final long problemPointer = getPointer();

        return CocoJNI.cocoEvaluateConstraint(problemPointer, x);
    }

    /**
     * Evaluates the function at the point x.
     *
     * @param x the point
     * @return the values of the objectives at the point x
     * @throws CocoException if COCO reports an error, e.g. the observer cannot write its data
     */
    public double[] evaluateFunction(final double[] x) {
        final long problemPointer = getPointer();

        return CocoJNI.cocoEvaluateFunction(problemPointer, x);
    }

    /**
     * @return the number of variables
     */
    public int getDimension() {
        return dimension;
    }

    /**
     * @return the number of evaluations of the function so far
     */
    public long getEvaluations() {
        final long problemPointer = getPointer();

        return CocoJNI.cocoProblemGetEvaluations(problemPointer);
    }

    /**
     * @return the number of evaluations of the constraints so far
     */
    public long getEvaluationsConstraints() {
        final long problemPointer = getPointer();

        return CocoJNI.cocoProblemGetEvaluationsConstraints(problemPointer);
    }

    /**
     * @return COCO's id of the problem, e.g. {@code bbob_f001_i01_d02}
     */
    public String getId() {
        return id;
    }

    /**
     * @return the index of the problem in its suite
     */
    public long getIndex() {
        return index;
    }

    /**
     * @return the largest values of interest of the objectives, or {@code null} for a single-objective
     *   problem, for which COCO does not define them
     */
    public double[] getLargestFValuesOfInterest() {
        final long problemPointer = getPointer();

        return CocoJNI.cocoProblemGetLargestFValuesOfInterest(problemPointer);
    }

    /**
     * @param index the index of the variable
     * @return the largest value of interest of the variable (COCO's region of interest, not a bound)
     */
    public double getLargestValueOfInterest(final int index) {
        return upperBounds[index];
    }

    /**
     * @return the largest values of interest of the variables (COCO's region of interest, not bounds)
     */
    public double[] getLargestValuesOfInterest() {
        return upperBounds;
    }

    /**
     * @return COCO's name of the problem
     */
    public String getName() {
        return name;
    }

    /**
     * @return the number of constraints
     */
    public int getNumberOfConstraints() {
        return numberOfConstraints;
    }

    /**
     * @return the number of integer variables
     */
    public int getNumberOfIntegerVariables() {
        return numberOfIntegerVariables;
    }

    /**
     * @return the number of objectives
     */
    public int getNumberOfObjectives() {
        return numberOfObjectives;
    }

    /**
     * @return the pointer of the coco_problem_t object
     * @throws IllegalStateException if the problem is closed
     */
    public long getPointer() {
        if(closed) {
            throw new IllegalStateException("The COCO problem " + id + " is closed.");
        }
        return pointer;
    }

    /**
     * @param index the index of the variable
     * @return the smallest value of interest of the variable (COCO's region of interest, not a bound)
     */
    public double getSmallestValueOfInterest(final int index) {
        return lowerBounds[index];
    }

    /**
     * @return the smallest values of interest of the variables (COCO's region of interest, not bounds)
     */
    public double[] getSmallestValuesOfInterest() {
        return lowerBounds;
    }

    /**
     * @return whether the problem is closed
     */
    public boolean isClosed() {
        return closed;
    }

    /**
     * @return whether an evaluation has hit the final target of the problem
     */
    public boolean isFinalTargetHit() {
        final long problemPointer = getPointer();
        final int finalTargetHit = CocoJNI.cocoProblemIsFinalTargetHit(problemPointer);

        return finalTargetHit == 1;
    }

    /**
     * @param observer an observer
     * @return whether the observer observes the problem: the problem came from a {@link Benchmark}
     *   with the observer
     */
    boolean isObservedBy(final Observer observer) {
        return this.observer == observer;
    }

    /**
     * @return whether the problem belongs to the caller (true) or to its suite (false)
     */
    public boolean isOwnedByCaller() {
        return ownedByCaller;
    }

    /**
     * Marks the problem closed without freeing it: its suite freed it.
     */
    synchronized void markFreedBySuite() {
        closed = true;
    }

    /**
     * Recommends the solution x: COCO logs it, but does not return its function values.
     *
     * @param x the solution
     */
    public void recommendSolution(final double[] x) {
        final long problemPointer = getPointer();

        CocoJNI.cocoRecommendSolution(problemPointer, x);
    }

    /**
     * @return COCO's id of the problem
     */
    @Override
    public String toString() {
        return getId();
    }
}
