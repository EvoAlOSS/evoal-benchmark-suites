package de.evoal.benchmark.coco.binding;

/**
 * Loads the native library of the binding in a JVM of its own, for {@link CocoJNITest}: prints
 *   {@value #LOADED} and exits with 0 if the library loads, prints the error and exits with 1
 *   otherwise.
 */
public final class LibraryProbe {
    static final String LOADED = "loaded";

    private LibraryProbe() {
    }

    /**
     * Loads the library by calling the binding.
     *
     * @param arguments Not used. The test passes the system properties to the JVM.
     */
    public static void main(final String[] arguments) {
        try {
            CocoJNI.evoalSetLogLevel("error");
            System.out.println(LOADED);
        } catch(final UnsatisfiedLinkError e) {
            final String message = e.getMessage();
            System.out.println(message);
            System.exit(1);
        }
    }
}
