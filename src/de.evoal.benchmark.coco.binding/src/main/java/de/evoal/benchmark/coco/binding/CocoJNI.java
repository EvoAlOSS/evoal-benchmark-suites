package de.evoal.benchmark.coco.binding;

//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * This class contains the declaration of all the CocoJNI functions. 
 */
public class CocoJNI {
	private final static String LIBNAME = "CocoJNI";
//	private final static Logger log = LoggerFactory.getLogger(CocoJNI.class);
	private final static String BASEPATH = "/de/evoal/benchmark/coco/binding/lib/";

	/* Load the library */
	static {
		/*
		try {
			log.info("Loading library from specified library path.");
			System.loadLibrary(LIBNAME);
		} catch (final UnsatisfiedLinkError e) {
			log.info("Unpacking pre-packaged library.");
			// try loading from jar file
			final String arch = System.getProperties().getProperty("os.arch");
			final String libraryName = System.mapLibraryName(LIBNAME);
			final String archiveLibrary = BASEPATH + arch + "/" + libraryName;

			log.info("Unzipping {} from {}.", libraryName, archiveLibrary);
			try {
				final File temporaryDir = Files.createTempDirectory("evoal-coco").toFile();
				temporaryDir.deleteOnExit();

				File temp = new File(temporaryDir, libraryName);

				try (InputStream is = CocoJNI.class.getResourceAsStream(archiveLibrary)) {
					if (is == null) {
						log.error("Library stream is null. Unable to load Coco");
					}
					Files.copy(is, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
				} catch (final Exception e2) {
					temp.delete();
					System.err.println("Failed to load CoCo library: " + archiveLibrary);
				}

				System.load(temp.getAbsolutePath());
			} catch (final Exception e2) {
				System.err.println("Failed to load Coco library: " + archiveLibrary);
			}
		}
		 */
	}

	/* Native methods */
	public static native void cocoSetLogLevel(String logLevel);

	// Observer
	public static native long cocoGetObserver(String observerName, String observerOptions);
	public static native void cocoFinalizeObserver(long observerPointer);
	public static native long cocoProblemAddObserver(long problemPointer, long observerPointer);
	public static native long cocoProblemRemoveObserver(long problemPointer, long observerPointer);
	public static native void cocoObserverSignalRestart(long observerPointer, long problemPointer);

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
