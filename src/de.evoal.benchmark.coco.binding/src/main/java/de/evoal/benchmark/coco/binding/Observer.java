package de.evoal.benchmark.coco.binding;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A COCO observer (coco_observer_t), which writes the data of the problems it observes. It is
 *   freed with {@link #close()} (or {@link #finalizeObserver()}) after the suites of its
 *   benchmarks: freeing a suite frees its last observed problem, whose logger writes into the
 *   observer's data. Closing the observer while a suite of one of its benchmarks is open therefore
 *   fails with an {@link IllegalStateException} instead of crashing in COCO's C code. A closed
 *   observer rejects every call that would go to COCO.
 * <p>
 * COCO's errors come as a {@link CocoException}. The observer can be closed as usual after an
 *   error.
 */
public class Observer implements AutoCloseable {
    private volatile boolean closed;

    private final String name;

    /**
     * The pointer to the coco_observer_t object.
     */
    private final long pointer;

    /**
     * The suites of the benchmarks with this observer, see {@link #observe(Suite)}.
     */
    private final List<Suite> suites = new ArrayList<>();

    /**
     * Creates the observer. See http://numbbo.github.io/coco-doc/C/#observer-parameters for the
     *   observers and their options.
     *
     * @param observerName the name of COCO's observer, e.g. {@code bbob}
     * @param observerOptions the options of the observer
     * @throws Exception if the native call fails, with a {@link CocoException} as the cause if COCO
     *   reports an error. COCO detects some invalid options only after it wrote beyond its buffers,
     *   so the caller checks them before. COCO gives no observer (pointer 0) for
     *   {@code no_observer}
     */
    public Observer(final String observerName, final String observerOptions) throws Exception {
        try {
            pointer = CocoJNI.evoalGetObserver(observerName, observerOptions);
            name = observerName;
        } catch(final Exception e) {
            throw new Exception("Observer constructor failed.", e);
        }
    }

    /**
     * Frees the observer and marks it closed. Closing a closed observer does nothing.
     *
     * @throws IllegalStateException if a suite of a benchmark with this observer is still open
     * @throws CocoException if COCO reports an error while freeing (the observer is closed
     *   nevertheless)
     */
    @Override
    public synchronized void close() {
        if(closed) {
            return;
        }
        for(final Suite suite : suites) {
            if(!suite.isClosed()) {
                throw new IllegalStateException("The COCO observer '" + name
                        + "' cannot be closed while the suite '" + suite.getName()
                        + "' that it observes is open: close the suite first.");
            }
        }
        closed = true;
        suites.clear();
        CocoJNI.cocoFinalizeObserver(pointer);
    }

    /**
     * Finalises the observer: {@link #close()}.
     *
     * @throws Exception if a suite of a benchmark with this observer is still open, or with a
     *   {@link CocoException} as the cause if COCO reports an error while freeing
     */
    public void finalizeObserver() throws Exception {
        try {
            close();
        } catch(final Exception e) {
            throw new Exception("Observer finalization failed.", e);
        }
    }

    /**
     * @return the name of COCO's observer
     */
    public String getName() {
        return name;
    }

    /**
     * @return the pointer of the coco_observer_t object
     * @throws IllegalStateException if the observer is closed
     */
    public long getPointer() {
        if(closed) {
            throw new IllegalStateException("The COCO observer '" + name + "' is closed.");
        }
        return pointer;
    }

    /**
     * @return whether the observer is closed
     */
    public boolean isClosed() {
        return closed;
    }

    /**
     * Records that a benchmark observes the problems of the suite, so the observer is not closed
     *   while the suite is open.
     *
     * @param suite the suite of the benchmark
     */
    synchronized void observe(final Suite suite) {
        suites.removeIf(Suite::isClosed);
        suites.add(suite);
    }

    /**
     * Tells the observer that the algorithm restarted on the problem. The bbob and bbob-biobj
     *   observers mark the next evaluation of the problem as a restart in its data ({@code .rdat}),
     *   if the problem has been evaluated before. The other observers ignore it.
     * <p>
     * COCO's loggers take the problem's data as their own without a check, so a problem that this
     *   observer does not observe would make COCO read the wrong memory or abort the process. The
     *   method therefore accepts only an open problem of a {@link Benchmark} with this observer.
     *   It is not safe against fetching the next problem of the benchmark at the same time, as the
     *   suite frees the previous problem then.
     *
     * @param problem the problem on which the algorithm restarted
     * @throws NullPointerException if the problem is {@code null}
     * @throws IllegalStateException if the observer is closed
     * @throws IllegalArgumentException if the problem is closed or this observer does not observe it
     *   (a problem of {@link Suite#getProblemByFuncDimInst} or of a benchmark with another observer)
     * @throws CocoException if COCO reports an error
     */
    public synchronized void signalRestart(final Problem problem) {
        Objects.requireNonNull(problem, "problem");
        final long observerPointer = getPointer();
        if(!problem.isObservedBy(this)) {
            throw new IllegalArgumentException("The COCO observer '" + name + "' does not observe the problem "
                    + problem.getId() + ": only a problem of a benchmark with the observer can restart.");
        }
        if(problem.isClosed()) {
            throw new IllegalArgumentException("The COCO problem " + problem.getId() + " is closed.");
        }

        CocoJNI.cocoObserverSignalRestart(observerPointer, problem.getPointer());
    }

    /**
     * @return the name of COCO's observer
     */
    @Override
    public String toString() {
        return getName();
    }
}
