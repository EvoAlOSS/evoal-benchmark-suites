package de.evoal.benchmark.coco.binding;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * This class contains the declaration of all the CocoJNI functions.
 *
 * Loading the class loads the native library (COCO's C code and its JNI code). If the system
 *   property {@value #LIBRARY_PROPERTY} is set, it is the absolute path of the library, which is
 *   loaded as it is, e.g. a library built with {@code native/build-native.sh} for another
 *   platform. Otherwise the library of the platform comes from the jar:
 *   {@code lib/<platform>/libCocoJNI.<so|dylib>} next to this class, with {@code <platform>}
 *   {@code linux-x86_64} or {@code macos-aarch64}. It is copied into a temporary folder
 *   ({@code java.io.tmpdir}), because the JVM loads libraries from files only. On other
 *   platforms, loading fails with an {@link UnsatisfiedLinkError} that says how to build the
 *   library.
 * <p>
 * When the library is loaded, it sets the C library's {@code LC_NUMERIC} to {@code "C"} for the
 *   whole process ({@code JNI_OnLoad}), so COCO writes and reads numbers with a decimal point in
 *   every locale. The other categories stay as the environment sets them.
 * <p>
 * The functions with the prefix {@code evoal} are the binding's own versions of COCO's functions
 *   of the same purpose, which release the strings they get. COCO's versions stay declared, as
 *   {@code update-coco.sh} replaces the C code that implements them.
 */
public class CocoJNI {
	/**
	 * The system property with the absolute path of the native library.
	 */
	public static final String LIBRARY_PROPERTY = "evoal.coco.library";

	private final static String LIBRARY_FOLDER = "/de/evoal/benchmark/coco/binding/lib/";

	private static final System.Logger LOGGER = System.getLogger(CocoJNI.class.getName());

	/* Load the library */
	static {
		final String configuredLibrary = System.getProperty(LIBRARY_PROPERTY);
		if (configuredLibrary == null) {
			loadLibraryOfTheJar();
		} else {
			loadConfiguredLibrary(configuredLibrary);
		}
	}

	/**
	 * Loads the library of the system property {@value #LIBRARY_PROPERTY}.
	 */
	private static void loadConfiguredLibrary(final String library) {
		final Path file = Path.of(library);
		if (!file.isAbsolute()) {
			throw new UnsatisfiedLinkError("The native library of the COCO binding (system property " + LIBRARY_PROPERTY
					+ ") must be an absolute path, not " + library + ".");
		}
		if (Files.isDirectory(file)) {
			throw new UnsatisfiedLinkError("The native library " + library + " of the COCO binding (system property "
					+ LIBRARY_PROPERTY + ") is a folder, not a library file.");
		}
		if (!Files.isRegularFile(file)) {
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

		try (InputStream stream = CocoJNI.class.getResourceAsStream(resource)) {
			if (stream == null) {
				throw new UnsatisfiedLinkError("The COCO binding has no native library for the platform " + platform
						+ " (" + resource + "). The supported platforms are linux-x86_64 and macos-aarch64. "
						+ "native/build-native.sh of the binding builds the library on another platform, the system "
						+ "property " + LIBRARY_PROPERTY + " names it.");
			}

			final Path folder = Files.createTempDirectory("evoal-coco");
			final Path file = folder.resolve(library);
			Files.copy(stream, file, StandardCopyOption.REPLACE_EXISTING);
			file.toFile().deleteOnExit();
			folder.toFile().deleteOnExit();

			System.load(file.toAbsolutePath().toString());
		} catch (final IOException e) {
			throw new UncheckedIOException("Cannot copy the native library " + resource + " of the COCO binding.", e);
		}
	}

	/* Native methods */

	/**
	 * COCO's function, which does not release the string. Use {@link #evoalSetLogLevel(String)}.
	 */
	public static native void cocoSetLogLevel(String logLevel);

	/**
	 * Sets COCO's log level ({@code error}, {@code warning}, {@code info} or {@code debug}) and
	 *   releases the string, unlike COCO's {@link #cocoSetLogLevel(String)}.
	 */
	public static native void evoalSetLogLevel(String logLevel);

	// Observer

	/**
	 * COCO's function, which does not release the strings. Use
	 *   {@link #evoalGetObserver(String, String)}.
	 */
	public static native long cocoGetObserver(String observerName, String observerOptions);

	/**
	 * Creates a COCO observer and releases the strings, unlike COCO's
	 *   {@link #cocoGetObserver(String, String)}.
	 *
	 * @return the pointer of the observer
	 */
	public static native long evoalGetObserver(String observerName, String observerOptions);
	public static native void cocoFinalizeObserver(long observerPointer);
	public static native long cocoProblemAddObserver(long problemPointer, long observerPointer);
	public static native long cocoProblemRemoveObserver(long problemPointer, long observerPointer);

	// Suite

	/**
	 * COCO's function, which does not release the strings. Use
	 *   {@link #evoalGetSuite(String, String, String)}.
	 */
	public static native long cocoGetSuite(String suiteName, String suiteInstance, String suiteOptions);

	/**
	 * Creates a COCO suite and releases the strings, unlike COCO's
	 *   {@link #cocoGetSuite(String, String, String)}.
	 *
	 * @return the pointer of the suite, or 0 if COCO cannot create it
	 */
	public static native long evoalGetSuite(String suiteName, String suiteInstance, String suiteOptions);
	public static native void cocoFinalizeSuite(long suitePointer);
	public static native long cocoSuiteGetNumberOfProblems(long suitePointer);

	// Problem
	public static native long cocoSuiteGetNextProblem(long suitePointer, long observerPointer);
	public static native long cocoSuiteGetProblem(long suitePointer, long problemIndex);
	public static native long cocoSuiteGetProblemByFuncDimInst(long suitePointer, long function, long dimension, long instance);

	/**
	 * Frees a problem that belongs to the caller ({@code coco_problem_free}): a problem of
	 *   {@link #cocoSuiteGetProblemByFuncDimInst} or {@link #cocoSuiteGetProblem}. A problem of
	 *   {@link #cocoSuiteGetNextProblem} belongs to its suite, which frees it itself.
	 */
	public static native void cocoProblemFree(long problemPointer);

	// Functions
	public static native double[] cocoEvaluateFunction(long problemPointer, double[] x);
	public static native double[] cocoEvaluateConstraint(long problemPointer, double[] x);
	public static native void cocoRecommendSolution(long problemPointer, double[] x);

	// Getters
	public static native int cocoProblemGetDimension(long problemPointer);
	public static native int cocoProblemGetNumberOfObjectives(long problemPointer);
	public static native int cocoProblemGetNumberOfConstraints(long problemPointer);

	public static native double[] cocoProblemGetSmallestValuesOfInterest(long problemPointer);
	public static native double[] cocoProblemGetLargestValuesOfInterest(long problemPointer);
	public static native int cocoProblemGetNumberOfIntegerVariables(long problemPointer);

	public static native double[] cocoProblemGetLargestFValuesOfInterest(long problemPointer);

	public static native String cocoProblemGetId(long problemPointer);
	public static native String cocoProblemGetName(long problemPointer);

	public static native long cocoProblemGetEvaluations(long problemPointer);
	public static native long cocoProblemGetEvaluationsConstraints(long problemPointer);
	public static native long cocoProblemGetIndex(long problemPointer);

	public static native int cocoProblemIsFinalTargetHit(long problemPointer);
}
