package de.evoal.benchmark.coco.binding;

/**
 * An error that COCO's C code reports ({@code coco_error}), e.g. a result folder that it cannot
 *   create or a second bbob observer while the logger of another one is open. COCO's own runtime
 *   ends the process on such an error. The binding's native functions throw it instead and return
 *   to Java.
 * <p>
 * The objects of the call can be closed as usual. Further calls work after errors that leave
 *   COCO's state as it was (e.g. a second bbob observer while another one is open), but a problem
 *   whose observer failed should not be evaluated again: COCO may have left the observer's state
 *   half changed. What the failed call had allocated in C stays allocated. COCO's message is the
 *   message of the exception, with every byte that is not part of a valid modified UTF-8 sequence
 *   of at most 3 bytes replaced by {@code ?}.
 */
public class CocoException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with COCO's message. The native code calls it.
     *
     * @param message COCO's message
     */
    public CocoException(final String message) {
        super(message);
    }
}
