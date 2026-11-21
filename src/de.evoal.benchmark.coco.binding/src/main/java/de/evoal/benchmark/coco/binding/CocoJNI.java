package de.evoal.benchmark.coco.binding;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/**
 * This class contains the declaration of all the CocoJNI functions.
 *
 * Loading the class loads the native library (COCO's C code and its JNI code) of the platform from
 *   the jar: {@code lib/<platform>/libCocoJNI.<so|dylib>} next to this class, with {@code <platform>}
 *   {@code linux-x86_64} or {@code macos-aarch64}. The library is copied into a temporary folder,
 *   because the JVM loads libraries from files only. On other platforms, loading fails with an
 *   {@link UnsatisfiedLinkError} that says how to build the library ({@code native/build-native.sh}).
 */
public class CocoJNI {
	private final static String LIBRARY_FOLDER = "/de/evoal/benchmark/coco/binding/lib/";

	/* Load the library */
	static {
		final String platform = platform();
		final String library = System.mapLibraryName("CocoJNI");
		final String resource = LIBRARY_FOLDER + platform + "/" + library;

		try (InputStream stream = CocoJNI.class.getResourceAsStream(resource)) {
			if (stream == null) {
				throw new UnsatisfiedLinkError("The COCO binding has no native library for the platform " + platform
						+ " (" + resource + "); the supported platforms are linux-x86_64 and macos-aarch64. "
						+ "native/build-native.sh of the binding builds the library on another platform.");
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

	/**
	 * @return the platform of the running JVM as the folder name of its library, e.g. linux-x86_64.
	 */
	static String platform() {
		final String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
		final String architecture = System.getProperty("os.arch").toLowerCase(Locale.ROOT);

		final String osName = os.startsWith("linux") ? "linux" : os.startsWith("mac") ? "macos" : os.replace(' ', '-');
		final String architectureName = switch (architecture) {
			case "amd64", "x86_64" -> "x86_64";
			case "aarch64", "arm64" -> "aarch64";
			default -> architecture;
		};
		return osName + "-" + architectureName;
	}

	/* Native methods */
	public static native void cocoSetLogLevel(String logLevel);

	// Observer
	public static native long cocoGetObserver(String observerName, String observerOptions);
	public static native void cocoFinalizeObserver(long observerPointer);
	public static native long cocoProblemAddObserver(long problemPointer, long observerPointer);
	public static native long cocoProblemRemoveObserver(long problemPointer, long observerPointer);

	// Suite
	public static native long cocoGetSuite(String suiteName, String suiteInstance, String suiteOptions);
	public static native void cocoFinalizeSuite(long suitePointer);
	public static native long cocoSuiteGetNumberOfProblems(long suitePointer);

	// Problem
	public static native long cocoSuiteGetNextProblem(long suitePointer, long observerPointer);
	public static native long cocoSuiteGetProblem(long suitePointer, long problemIndex);
	public static native long cocoSuiteGetProblemByFuncDimInst(long suitePointer, long function, long dimension, long instance);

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
