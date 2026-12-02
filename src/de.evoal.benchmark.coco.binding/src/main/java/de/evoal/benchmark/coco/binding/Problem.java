package de.evoal.benchmark.coco.binding;

/**
 * The problem contains some basic properties of the coco_problem_t structure that can be accessed
 * through its getter functions.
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
 */
public class Problem implements AutoCloseable {

	private final long pointer; // Pointer to the coco_problem_t object

	/**
	 * Whether the problem belongs to the caller, who frees it, or to its suite.
	 */
	private final boolean ownedByCaller;

	private volatile boolean closed;

	private int dimension;
	private int number_of_objectives;
	private int number_of_constraints;

	private double[] lower_bounds;
	private double[] upper_bounds;
	private int number_of_integer_variables;

	private String id;
	private String name;

	private long index;

	/**
	 * Constructs the problem from the pointer.
	 * @param pointer pointer to the coco_problem_t object
	 * @param ownedByCaller whether the problem belongs to the caller (true) or to its suite (false)
	 * @throws Exception
	 */
	Problem(long pointer, boolean ownedByCaller) throws Exception {

		super();
		try {
			this.dimension = CocoJNI.cocoProblemGetDimension(pointer);
			this.number_of_objectives = CocoJNI.cocoProblemGetNumberOfObjectives(pointer);
			this.number_of_constraints = CocoJNI.cocoProblemGetNumberOfConstraints(pointer);

			this.lower_bounds = CocoJNI.cocoProblemGetSmallestValuesOfInterest(pointer);
			this.upper_bounds = CocoJNI.cocoProblemGetLargestValuesOfInterest(pointer);
			this.number_of_integer_variables = CocoJNI.cocoProblemGetNumberOfIntegerVariables(pointer);

			this.id = CocoJNI.cocoProblemGetId(pointer);
			this.name = CocoJNI.cocoProblemGetName(pointer);

			this.index = CocoJNI.cocoProblemGetIndex(pointer);
		} catch (Exception e) {
			throw new Exception("Problem constructor failed.", e);
		}
		this.pointer = pointer;
		this.ownedByCaller = ownedByCaller;
	}

	/**
	 * Evaluates the function in point x and returns the result as an array of doubles.
	 * @param x
	 * @return the result of the function evaluation in point x
	 */
	public double[] evaluateFunction(double[] x) {
		return CocoJNI.cocoEvaluateFunction(this.getPointer(), x);
	}

	/**
	 * Evaluates the constraint in point x and returns the result as an array of doubles.
	 * @param x
	 * @return the result of the constraint evaluation in point x
	 */
	public double[] evaluateConstraint(double[] x) {
		return CocoJNI.cocoEvaluateConstraint(this.getPointer(), x);
	}

	/**
	 * Recommends solution x (the solution is logged, but its function values are not returned)
	 * @param x
	 */
	public void recommendSolution(double[] x) {
		CocoJNI.cocoRecommendSolution(this.getPointer(), x);
	}

	/**
	 * Frees the problem if it belongs to the caller, and marks it closed. A problem that belongs to
	 *   its suite is only marked closed, its suite frees it. Closing a closed problem does nothing.
	 */
	@Override
	public synchronized void close() {
		if (this.closed) {
			return;
		}
		this.closed = true;
		if (this.ownedByCaller) {
			CocoJNI.cocoProblemFree(this.pointer);
		}
	}

	/**
	 * Marks the problem closed without freeing it: its suite freed it.
	 */
	synchronized void markFreedBySuite() {
		this.closed = true;
	}

	/**
	 * @return whether the problem is closed
	 */
	public boolean isClosed() {
		return this.closed;
	}

	/**
	 * @return whether the problem belongs to the caller (true) or to its suite (false)
	 */
	public boolean isOwnedByCaller() {
		return this.ownedByCaller;
	}

	// Getters

	/**
	 * @return the pointer of the coco_problem_t object
	 * @throws IllegalStateException if the problem is closed
	 */
	public long getPointer() {
		if (this.closed) {
			throw new IllegalStateException("The COCO problem " + this.id + " is closed.");
		}
		return this.pointer;
	}

	public int getDimension() {
		return this.dimension;
	}

	public int getNumberOfObjectives() {
		return this.number_of_objectives;
	}

	public int getNumberOfConstraints() {
		return this.number_of_constraints;
	}

	public double[] getSmallestValuesOfInterest() {
		return this.lower_bounds;
	}

	public double getSmallestValueOfInterest(int index) {
		return this.lower_bounds[index];
	}

	public double[] getLargestValuesOfInterest() {
		return this.upper_bounds;
	}

	public double getLargestValueOfInterest(int index) {
		return this.upper_bounds[index];
	}

	public int getNumberOfIntegerVariables() {
		return this.number_of_integer_variables;
	}

	public double[] getLargestFValuesOfInterest() {
		return CocoJNI.cocoProblemGetLargestFValuesOfInterest(this.getPointer());
	}

	public String getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	public long getEvaluations() {
		return CocoJNI.cocoProblemGetEvaluations(this.getPointer());
	}

	public long getEvaluationsConstraints() {
		return CocoJNI.cocoProblemGetEvaluationsConstraints(this.getPointer());
	}

	public long getIndex() {
		return this.index;
	}

	public boolean isFinalTargetHit() {
		return (CocoJNI.cocoProblemIsFinalTargetHit(this.getPointer()) == 1);
	}

	/* toString method */
	@Override
	public String toString() {
		return this.getId();
	}
}
