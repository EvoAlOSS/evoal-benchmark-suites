package de.evoal.benchmark.coco.main;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Checks that the COCO objects of a run are closed at its end in the reverse order of their
 *   registration (a problem before its suite), and that a failing object does not keep the others
 *   open. EvoAl's run scope calls {@link CocoNativeObjects#closeAll()} as the bean's
 *   {@code @PreDestroy} method, the test calls it directly.
 */
public class CocoNativeObjectsTest {
    @Test
    public void objectsAreClosedInReverseOrder() {
        final List<String> closed = new ArrayList<>();
        final CocoNativeObjects objects = new CocoNativeObjects();
        objects.register(() -> closed.add("suite"));
        objects.register(() -> closed.add("problem"));

        objects.closeAll();

        Assertions.assertEquals(List.of("problem", "suite"), closed);
    }

    @Test
    public void aFailingObjectDoesNotKeepTheOthersOpen() {
        final List<String> closed = new ArrayList<>();
        final CocoNativeObjects objects = new CocoNativeObjects();
        objects.register(() -> closed.add("suite"));
        objects.register(() -> {
            throw new IllegalStateException("cannot close");
        });

        objects.closeAll();

        Assertions.assertEquals(List.of("suite"), closed);
    }

    @Test
    public void closingTwiceClosesOnce() {
        final List<String> closed = new ArrayList<>();
        final CocoNativeObjects objects = new CocoNativeObjects();
        objects.register(() -> closed.add("problem"));

        objects.closeAll();
        objects.closeAll();

        Assertions.assertEquals(List.of("problem"), closed);
    }
}
