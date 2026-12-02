package de.evoal.benchmark.coco.main;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Checks that the COCO objects of a run are closed at its end in the reverse order of their
 *   registration (a problem before its suite), and that a failing object does not keep the others
 *   open. EvoAl's run scope calls {@link CocoNativeObjects#closeAll()} as the bean's
 *   {@code @PreDestroy} method, the test calls it directly.
 */
public class CocoNativeObjectsTest {
    @Nested
    @DisplayName("given the COCO objects of a run")
    class ObjectsOfARun {
        private final List<String> closed = new ArrayList<>();

        private final CocoNativeObjects objects = new CocoNativeObjects();

        @Test
        public void aFailingObjectDoesNotKeepTheOthersOpen() {
            // given
            objects.register(() -> closed.add("suite"));
            objects.register(() -> {
                throw new IllegalStateException("cannot close");
            });

            // when
            objects.closeAll();

            // then
            Assertions.assertEquals(List.of("suite"), closed);
        }

        @Test
        public void closingTwiceClosesOnce() {
            // given
            objects.register(() -> closed.add("problem"));

            // when
            objects.closeAll();
            objects.closeAll();

            // then
            Assertions.assertEquals(List.of("problem"), closed);
        }

        @Test
        public void objectsAreClosedInReverseOrder() {
            // given
            objects.register(() -> closed.add("suite"));
            objects.register(() -> closed.add("problem"));

            // when
            objects.closeAll();

            // then
            Assertions.assertEquals(List.of("problem", "suite"), closed);
        }
    }
}
