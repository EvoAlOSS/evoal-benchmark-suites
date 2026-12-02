package de.evoal.benchmark.coco.binding;

import java.util.ArrayList;
import java.util.List;

/**
 * A COCO observer (coco_observer_t), which writes the data of the problems it observes. It is
 *   freed with {@link #close()} (or {@link #finalizeObserver()}) after the suites of its
 *   benchmarks: freeing a suite frees its last observed problem, whose logger writes into the
 *   observer's data. Closing the observer while a suite of one of its benchmarks is open therefore
 *   fails with an {@link IllegalStateException} instead of crashing in COCO's C code. A closed
 *   observer rejects every call that would go to COCO.
 */
public class Observer implements AutoCloseable {

	private final long pointer; // Pointer to the coco_observer_t object
	private final String name;

	private volatile boolean closed;

	/**
	 * The suites of the benchmarks with this observer, see {@link #observe(Suite)}.
	 */
	private final List<Suite> suites = new ArrayList<>();

	/**
	 * Constructs the observer from observerName and observerOptions.
	 * See http://numbbo.github.io/coco-doc/C/#observer-parameters for more information on
	 * valid observer parameters.
	 * @param observerName
	 * @param observerOptions
	 * @throws Exception
	 */
	public Observer(String observerName, String observerOptions) throws Exception {
		super();
		try {
			this.pointer = CocoJNI.evoalGetObserver(observerName, observerOptions);
			this.name = observerName;
		} catch (Exception e) {
			throw new Exception("Observer constructor failed.", e);
		}
	}

	/**
	 * Records that a benchmark observes the problems of the suite, so the observer is not closed
	 *   while the suite is open.
	 */
	synchronized void observe(final Suite suite) {
		this.suites.removeIf(Suite::isClosed);
		this.suites.add(suite);
	}

	/**
	 * Finalizes the observer: {@link #close()}.
	 * @throws Exception
	 */
	public void finalizeObserver() throws Exception {
		try {
			this.close();
		} catch (Exception e) {
			throw new Exception("Observer finalization failed.", e);
		}
	}

	/**
	 * Frees the observer and marks it closed. Closing a closed observer does nothing.
	 *
	 * @throws IllegalStateException if a suite of a benchmark with this observer is still open
	 */
	@Override
	public synchronized void close() {
		if (this.closed) {
			return;
		}
		for (final Suite suite : this.suites) {
			if (!suite.isClosed()) {
				throw new IllegalStateException("The COCO observer '" + this.name + "' cannot be closed while the suite '"
						+ suite.getName() + "' that it observes is open: close the suite first.");
			}
		}
		this.closed = true;
		this.suites.clear();
		CocoJNI.cocoFinalizeObserver(this.pointer);
	}

	/**
	 * @return whether the observer is closed
	 */
	public boolean isClosed() {
		return this.closed;
	}

	/**
	 * @return the pointer of the coco_observer_t object
	 * @throws IllegalStateException if the observer is closed
	 */
	public long getPointer() {
		if (this.closed) {
			throw new IllegalStateException("The COCO observer '" + this.name + "' is closed.");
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
