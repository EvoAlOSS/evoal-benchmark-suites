package de.evoal.benchmark.coco.binding;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * This class contains the declaration of all the CocoJNI functions.
 * <p>
 * Loading the class loads the native library (COCO's C code and its JNI code). If the system
 *   property {@value #LIBRARY_PROPERTY} is set, it is the absolute path of the library, which is
 *   loaded as it is, e.g. a library built with {@code native/build-native.sh} for another
 *   platform. Otherwise the library of the platform comes from the jar:
 *   {@code lib/<platform>/libCocoJNI.<so|dylib>} next to this class, with {@code <platform>}
 *   {@code linux-x86_64}, {@code linux-aarch64} or {@code macos-aarch64}. It is copied into a
 *   temporary folder ({@code java.io.tmpdir}), because the JVM loads libraries from files only. On
 *   other platforms, loading fails with an {@link UnsatisfiedLinkError} that says how to build the
 *   library.
 * <p>
 * When the library is loaded, it sets the C library's {@code LC_NUMERIC} to {@code "C"} for the
 *   whole process ({@code JNI_OnLoad}), so COCO writes and reads numbers with a decimal point in
 *   every locale. The other categories stay as the environment sets them.
 * <p>
 * The functions with the prefix {@code evoal} are the binding's own versions of COCO's functions
 *   of the same purpose, which release the strings they get. COCO's versions stay declared, as
 *   {@code update-coco.sh} replaces the C code that implements them. The pointers are those of COCO's
 *   C structures ({@code coco_observer_t}, {@code coco_suite_t}, {@code coco_problem_t}).
 * <p>
 * Every native function throws a {@link CocoException} when COCO reports an error during the call
 *   ({@code coco_error}), instead of ending the process as COCO's own runtime does. The native code
 *   guards each call for this ({@code evoal_guard.h}). A failed COCO {@code assert} still ends the
 *   process.
 */
public class CocoJNI {
    private static final String LIBRARY_FOLDER = "/de/evoal/benchmark/coco/binding/lib/";

    /**
     * The system property with the absolute path of the native library.
     */
    public static final String LIBRARY_PROPERTY = "evoal.coco.library";

    private static final System.Logger LOGGER = System.getLogger(CocoJNI.class.getName());

    // loads the native library
    static {
        final String configuredLibrary = System.getProperty(LIBRARY_PROPERTY);
        if(configuredLibrary == null) {
            loadLibraryOfTheJar();
        } else {
            loadConfiguredLibrary(configuredLibrary);
        }
    }

    /**
     * Evaluates the constraints of the problem at the point x ({@code coco_evaluate_constraint}).
     *
     * @return the values of the constraints
     */
    public static native double[] cocoEvaluateConstraint(final long problemPointer, final double[] x);

    /**
     * Evaluates the function of the problem at the point x ({@code coco_evaluate_function}).
     *
     * @return the values of the objectives
     */
    public static native double[] cocoEvaluateFunction(final long problemPointer, final double[] x);

    /**
     * Frees the observer ({@code coco_observer_free}), which writes its last data.
     */
    public static native void cocoFinalizeObserver(final long observerPointer);

    /**
     * Frees the suite and the problem it handed out last ({@code coco_suite_free}).
     */
    public static native void cocoFinalizeSuite(final long suitePointer);

    /**
     * COCO's function, which does not release the strings. Use
     *   {@link #evoalGetObserver(String, String)}.
     */
    public static native long cocoGetObserver(final String observerName, final String observerOptions);

    /**
     * COCO's function, which does not release the strings. Use
     *   {@link #evoalGetSuite(String, String, String)}.
     */
    public static native long cocoGetSuite(final String suiteName, final String suiteInstance,
                                           final String suiteOptions);

    /**
     * Tells the observer that the algorithm restarted on the problem ({@code coco_observer_signal_restart}).
     *   The bbob and bbob-biobj observers log the next evaluation of the problem as a restart, the
     *   others ignore it. The problem must be observed by the observer: COCO's loggers take the
     *   problem's data as their own without a check.
     */
    public static native void cocoObserverSignalRestart(final long observerPointer, final long problemPointer);

    /**
     * Adds the observer to the problem ({@code coco_problem_add_observer}).
     *
     * @return the pointer of the observed problem
     */
    public static native long cocoProblemAddObserver(final long problemPointer, final long observerPointer);

    /**
     * Frees a problem that belongs to the caller ({@code coco_problem_free}): a problem of
     *   {@link #cocoSuiteGetProblemByFuncDimInst} or {@link #cocoSuiteGetProblem}. A problem of
     *   {@link #cocoSuiteGetNextProblem} belongs to its suite, which frees it itself.
     */
    public static native void cocoProblemFree(final long problemPointer);

    /**
     * @return the number of variables of the problem
     */
    public static native int cocoProblemGetDimension(final long problemPointer);

    /**
     * @return the number of evaluations of the function of the problem so far
     */
    public static native long cocoProblemGetEvaluations(final long problemPointer);

    /**
     * @return the number of evaluations of the constraints of the problem so far
     */
    public static native long cocoProblemGetEvaluationsConstraints(final long problemPointer);

    /**
     * @return COCO's id of the problem, e.g. {@code bbob_f001_i01_d02}
     */
    public static native String cocoProblemGetId(final long problemPointer);

    /**
     * @return the index of the problem in its suite
     */
    public static native long cocoProblemGetIndex(final long problemPointer);

    /**
     * @return the largest values of interest of the objectives of the problem
     */
    public static native double[] cocoProblemGetLargestFValuesOfInterest(final long problemPointer);

    /**
     * @return the largest values of interest of the variables of the problem (COCO's region of interest,
     *   not bounds: COCO also evaluates points outside it)
     */
    public static native double[] cocoProblemGetLargestValuesOfInterest(final long problemPointer);

    /**
     * @return COCO's name of the problem
     */
    public static native String cocoProblemGetName(final long problemPointer);

    /**
     * @return the number of constraints of the problem
     */
    public static native int cocoProblemGetNumberOfConstraints(final long problemPointer);

    /**
     * @return the number of integer variables of the problem
     */
    public static native int cocoProblemGetNumberOfIntegerVariables(final long problemPointer);

    /**
     * @return the number of objectives of the problem
     */
    public static native int cocoProblemGetNumberOfObjectives(final long problemPointer);

    /**
     * @return the smallest values of interest of the variables of the problem (COCO's region of
     *   interest, not bounds: COCO also evaluates points outside it)
     */
    public static native double[] cocoProblemGetSmallestValuesOfInterest(final long problemPointer);

    /**
     * @return 1 if an evaluation has hit the final target of the problem, otherwise 0
     */
    public static native int cocoProblemIsFinalTargetHit(final long problemPointer);

    /**
     * Removes the observer from the problem ({@code coco_problem_remove_observer}).
     *
     * @return the pointer of the problem without the observer
     */
    public static native long cocoProblemRemoveObserver(final long problemPointer, final long observerPointer);

    /**
     * Recommends the solution x to the problem: COCO logs it, but does not return its function values
     *   ({@code coco_recommend_solution}).
     */
    public static native void cocoRecommendSolution(final long problemPointer, final double[] x);

    /**
     * COCO's function, which does not release the string. Use {@link #evoalSetLogLevel(String)}.
     */
    public static native void cocoSetLogLevel(final String logLevel);

    /**
     * Returns the next problem of the suite, observed by the observer ({@code coco_suite_get_next_problem}).
     *   COCO frees the problem it returned before.
     *
     * @return the pointer of the problem, which belongs to the suite, or 0 at the end of the suite
     */
    public static native long cocoSuiteGetNextProblem(final long suitePointer, final long observerPointer);

    /**
     * @return the number of problems of the suite
     */
    public static native long cocoSuiteGetNumberOfProblems(final long suitePointer);

    /**
     * Returns the problem of the suite with the index ({@code coco_suite_get_problem}).
     *
     * @return the pointer of the problem, which belongs to the caller
     */
    public static native long cocoSuiteGetProblem(final long suitePointer, final long problemIndex);

    /**
     * Returns the problem of the suite with the function, dimension and instance
     *   ({@code coco_suite_get_problem_by_function_dimension_instance}).
     *
     * @return the pointer of the problem, which belongs to the caller, or 0 if the suite has no such
     *   problem
     */
    public static native long cocoSuiteGetProblemByFuncDimInst(final long suitePointer, final long function,
                                                               final long dimension, final long instance);

    /**
     * Creates a COCO observer and releases the strings, unlike COCO's
     *   {@link #cocoGetObserver(String, String)}.
     *
     * @return the pointer of the observer, 0 for COCO's {@code no_observer}
     */
    public static native long evoalGetObserver(final String observerName, final String observerOptions);

    /**
     * Creates a COCO suite and releases the strings, unlike COCO's
     *   {@link #cocoGetSuite(String, String, String)}.
     *
     * @return the pointer of the suite, or 0 if COCO cannot create it
     */
    public static native long evoalGetSuite(final String suiteName, final String suiteInstance,
                                            final String suiteOptions);

    /**
     * Sets COCO's log level ({@code error}, {@code warning}, {@code info} or {@code debug}) and
     *   releases the string, unlike COCO's {@link #cocoSetLogLevel(String)}.
     */
    public static native void evoalSetLogLevel(final String logLevel);

    /**
     * Loads the library of the system property {@value #LIBRARY_PROPERTY}.
     */
    private static void loadConfiguredLibrary(final String library) {
        final Path file = Path.of(library);
        if(!file.isAbsolute()) {
            throw new UnsatisfiedLinkError("The native library of the COCO binding (system property "
                    + LIBRARY_PROPERTY + ") must be an absolute path, not " + library + ".");
        }
        if(Files.isDirectory(file)) {
            throw new UnsatisfiedLinkError("The native library " + library + " of the COCO binding (system property "
                    + LIBRARY_PROPERTY + ") is a folder, not a library file.");
        }
        if(!Files.isRegularFile(file)) {
            throw new UnsatisfiedLinkError("The native library " + library + " of the COCO binding (system property "
                    + LIBRARY_PROPERTY + ") does not exist.");
        }

        System.load(library);
        LOGGER.log(System.Logger.Level.INFO, "The COCO binding loaded the native library {0} (system property {1}).",
                   library, LIBRARY_PROPERTY);
    }

    /**
     * Loads the library of the platform from the jar.
     */
    private static void loadLibraryOfTheJar() {
        final String platform = CocoPlatform.name();
        final String library = System.mapLibraryName("CocoJNI");
        final String resource = LIBRARY_FOLDER + platform + "/" + library;

        try(InputStream stream = CocoJNI.class.getResourceAsStream(resource)) {
            if(stream == null) {
                throw new UnsatisfiedLinkError("The COCO binding has no native library for the platform " + platform
                        + " (" + resource + "). The supported platforms are linux-x86_64, linux-aarch64 and "
                        + "macos-aarch64. "
                        + "native/build-native.sh of the binding builds the library on another platform, the system "
                        + "property " + LIBRARY_PROPERTY + " names it.");
            }

            final Path folder = Files.createTempDirectory("evoal-coco");
            final Path file = folder.resolve(library);
            Files.copy(stream, file, StandardCopyOption.REPLACE_EXISTING);
            file.toFile().deleteOnExit();
            folder.toFile().deleteOnExit();

            final String absolutePath = file.toAbsolutePath().toString();
            System.load(absolutePath);
        } catch(final IOException e) {
            throw new UncheckedIOException("Cannot copy the native library " + resource + " of the COCO binding.", e);
        }
    }
}
