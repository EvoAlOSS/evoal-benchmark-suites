package de.evoal.benchmark.coco.main;

import java.util.ArrayDeque;
import java.util.Deque;

import jakarta.annotation.PreDestroy;

import de.evoal.core.api.cdi.RunScoped;

import lombok.extern.slf4j.Slf4j;

/**
 * The COCO objects of the current run that have to be freed when the run ends: the suites and
 *   problems of 'coco-function'. EvoAl creates an optimisation function once per run and never
 *   destroys it, so the function registers its COCO objects here, and the end of the run (the
 *   destruction of this run-scoped bean) closes them in the reverse order of their registration:
 *   a problem before its suite.
 */
@RunScoped
@Slf4j
public class CocoNativeObjects {
    /**
     * The registered objects, the last registered on top.
     */
    private final Deque<AutoCloseable> objects = new ArrayDeque<>();

    /**
     * Registers an object that is closed at the end of the run.
     *
     * @param object a COCO object of the binding (suite or problem)
     * @return the object
     */
    public synchronized <T extends AutoCloseable> T register(final T object) {
        objects.push(object);
        return object;
    }

    /**
     * Closes the registered objects in the reverse order of their registration. An object that
     *   fails to close is logged, and the others are closed anyway.
     */
    @PreDestroy
    synchronized void closeAll() {
        if (!objects.isEmpty()) {
            log.info("Freeing {} COCO objects at the end of the run.", objects.size());
        }
        while (!objects.isEmpty()) {
            final AutoCloseable object = objects.pop();
            try {
                object.close();
            } catch (final Exception e) {
                log.warn("Cannot free the COCO object {}.", object, e);
            }
        }
    }
}
