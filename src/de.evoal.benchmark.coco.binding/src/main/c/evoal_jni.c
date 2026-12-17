/*
 * The exported JNI functions of COCO's JNI code (de_evoal_benchmark_coco_binding_CocoJNI.c, which
 *   update-coco.sh generates and which includes coco.c), each behind a guard (evoal_guard.h): a COCO
 *   error during the call throws a CocoException instead of ending the process. build-native.sh
 *   compiles this file instead of COCO's JNI code. Part of the EvoAl benchmark suites (licence: see
 *   LICENSE.md of the repository).
 *
 * COCO's functions get other names (coco_jni_<method>) before its JNI code is included, so that the
 *   guards can take theirs. COCO's JNI header, which its JNI code includes, then declares the renamed
 *   functions, so they are exported as well. Java binds the exact names of the guards.
 *
 * Every JNI function of COCO's JNI code is renamed and renamed back below, and exactly one of this
 *   file and evoal_jni_extensions.c defines its guard: build-native.sh checks this rule. COCO's
 *   cocoRecommendSolution stays unused, as evoal_jni_extensions.c has its own, which also releases
 *   the array after a COCO error.
 */
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSetLogLevel coco_jni_cocoSetLogLevel
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoGetObserver coco_jni_cocoGetObserver
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemAddObserver coco_jni_cocoProblemAddObserver
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemRemoveObserver coco_jni_cocoProblemRemoveObserver
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoFinalizeObserver coco_jni_cocoFinalizeObserver
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoObserverSignalRestart coco_jni_cocoObserverSignalRestart
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoGetSuite coco_jni_cocoGetSuite
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoFinalizeSuite coco_jni_cocoFinalizeSuite
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetNumberOfProblems coco_jni_cocoSuiteGetNumberOfProblems
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetNextProblem coco_jni_cocoSuiteGetNextProblem
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetProblem coco_jni_cocoSuiteGetProblem
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetProblemByFuncDimInst coco_jni_cocoSuiteGetProblemByFuncDimInst
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoEvaluateFunction coco_jni_cocoEvaluateFunction
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoEvaluateConstraint coco_jni_cocoEvaluateConstraint
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoRecommendSolution coco_jni_cocoRecommendSolution
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetDimension coco_jni_cocoProblemGetDimension
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetNumberOfObjectives coco_jni_cocoProblemGetNumberOfObjectives
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetNumberOfConstraints coco_jni_cocoProblemGetNumberOfConstraints
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetSmallestValuesOfInterest coco_jni_cocoProblemGetSmallestValuesOfInterest
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetLargestValuesOfInterest coco_jni_cocoProblemGetLargestValuesOfInterest
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetNumberOfIntegerVariables coco_jni_cocoProblemGetNumberOfIntegerVariables
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetLargestFValuesOfInterest coco_jni_cocoProblemGetLargestFValuesOfInterest
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetId coco_jni_cocoProblemGetId
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetName coco_jni_cocoProblemGetName
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetEvaluations coco_jni_cocoProblemGetEvaluations
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetEvaluationsConstraints coco_jni_cocoProblemGetEvaluationsConstraints
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetIndex coco_jni_cocoProblemGetIndex
#define Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemIsFinalTargetHit coco_jni_cocoProblemIsFinalTargetHit

#include "de_evoal_benchmark_coco_binding_CocoJNI.c"

#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSetLogLevel
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoGetObserver
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemAddObserver
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemRemoveObserver
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoFinalizeObserver
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoObserverSignalRestart
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoGetSuite
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoFinalizeSuite
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetNumberOfProblems
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetNextProblem
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetProblem
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetProblemByFuncDimInst
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoEvaluateFunction
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoEvaluateConstraint
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoRecommendSolution
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetDimension
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetNumberOfObjectives
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetNumberOfConstraints
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetSmallestValuesOfInterest
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetLargestValuesOfInterest
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetNumberOfIntegerVariables
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetLargestFValuesOfInterest
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetId
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetName
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetEvaluations
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetEvaluationsConstraints
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetIndex
#undef Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemIsFinalTargetHit

#include "evoal_coco_runtime.c"

/*
 * Class:     CocoJNI
 * Method:    cocoSetLogLevel
 */
JNIEXPORT void JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSetLogLevel
(JNIEnv *jenv, jclass interface_cls, jstring jlog_level) {

  evoal_guard_t guard;

  EVOAL_GUARD(jenv, guard, );
  coco_jni_cocoSetLogLevel(jenv, interface_cls, jlog_level);
  evoal_guard_leave(&guard);
}

/*
 * Class:     CocoJNI
 * Method:    cocoGetObserver
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoGetObserver
(JNIEnv *jenv, jclass interface_cls, jstring jobserver_name, jstring jobserver_options) {

  evoal_guard_t guard;
  jlong result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoGetObserver(jenv, interface_cls, jobserver_name, jobserver_options);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemAddObserver
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemAddObserver
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer, jlong jobserver_pointer) {

  evoal_guard_t guard;
  jlong result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoProblemAddObserver(jenv, interface_cls, jproblem_pointer, jobserver_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemRemoveObserver
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemRemoveObserver
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer, jlong jobserver_pointer) {

  evoal_guard_t guard;
  jlong result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoProblemRemoveObserver(jenv, interface_cls, jproblem_pointer, jobserver_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoFinalizeObserver
 */
JNIEXPORT void JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoFinalizeObserver
(JNIEnv *jenv, jclass interface_cls, jlong jobserver_pointer) {

  evoal_guard_t guard;

  EVOAL_GUARD(jenv, guard, );
  coco_jni_cocoFinalizeObserver(jenv, interface_cls, jobserver_pointer);
  evoal_guard_leave(&guard);
}

/*
 * Class:     CocoJNI
 * Method:    cocoObserverSignalRestart
 */
JNIEXPORT void JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoObserverSignalRestart
(JNIEnv *jenv, jclass interface_cls, jlong jobserver_pointer, jlong jproblem_pointer) {

  evoal_guard_t guard;

  EVOAL_GUARD(jenv, guard, );
  coco_jni_cocoObserverSignalRestart(jenv, interface_cls, jobserver_pointer, jproblem_pointer);
  evoal_guard_leave(&guard);
}

/*
 * Class:     CocoJNI
 * Method:    cocoGetSuite
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoGetSuite
(JNIEnv *jenv, jclass interface_cls, jstring jsuite_name, jstring jsuite_instance, jstring jsuite_options) {

  evoal_guard_t guard;
  jlong result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoGetSuite(jenv, interface_cls, jsuite_name, jsuite_instance, jsuite_options);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoFinalizeSuite
 */
JNIEXPORT void JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoFinalizeSuite
(JNIEnv *jenv, jclass interface_cls, jlong jsuite_pointer) {

  evoal_guard_t guard;

  EVOAL_GUARD(jenv, guard, );
  coco_jni_cocoFinalizeSuite(jenv, interface_cls, jsuite_pointer);
  evoal_guard_leave(&guard);
}

/*
 * Class:     CocoJNI
 * Method:    cocoSuiteGetNumberOfProblems
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetNumberOfProblems
(JNIEnv *jenv, jclass interface_cls, jlong jsuite_pointer) {

  evoal_guard_t guard;
  jlong result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoSuiteGetNumberOfProblems(jenv, interface_cls, jsuite_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoSuiteGetNextProblem
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetNextProblem
(JNIEnv *jenv, jclass interface_cls, jlong jsuite_pointer, jlong jobserver_pointer) {

  evoal_guard_t guard;
  jlong result;

  evoal_guard_enter(&guard);
  if (sigsetjmp(guard.target, 0) != 0) {
    /* COCO frees the suite's current problem before it creates the next one, and sets the new one
     *   only at the end, so after an error the suite would free the freed problem again when it is
     *   freed itself */
    ((coco_suite_t *) jsuite_pointer)->current_problem = NULL;
    evoal_guard_throw(jenv, &guard);
    return 0;
  }
  result = coco_jni_cocoSuiteGetNextProblem(jenv, interface_cls, jsuite_pointer, jobserver_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoSuiteGetProblem
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetProblem
(JNIEnv *jenv, jclass interface_cls, jlong jsuite_pointer, jlong jproblem_index) {

  evoal_guard_t guard;
  jlong result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoSuiteGetProblem(jenv, interface_cls, jsuite_pointer, jproblem_index);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoSuiteGetProblemByFuncDimInst
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetProblemByFuncDimInst
(JNIEnv *jenv, jclass interface_cls, jlong jsuite_pointer, jlong jfunction, jlong jdimension, jlong jinstance) {

  evoal_guard_t guard;
  jlong result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoSuiteGetProblemByFuncDimInst(jenv, interface_cls, jsuite_pointer, jfunction, jdimension,
                                                     jinstance);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoEvaluateFunction
 */
JNIEXPORT jdoubleArray JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoEvaluateFunction
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer, jdoubleArray jx) {

  evoal_guard_t guard;
  jdoubleArray result;

  EVOAL_GUARD(jenv, guard, NULL);
  result = coco_jni_cocoEvaluateFunction(jenv, interface_cls, jproblem_pointer, jx);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoEvaluateConstraint
 */
JNIEXPORT jdoubleArray JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoEvaluateConstraint
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer, jdoubleArray jx) {

  evoal_guard_t guard;
  jdoubleArray result;

  EVOAL_GUARD(jenv, guard, NULL);
  result = coco_jni_cocoEvaluateConstraint(jenv, interface_cls, jproblem_pointer, jx);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetDimension
 */
JNIEXPORT jint JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetDimension
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jint result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoProblemGetDimension(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetNumberOfObjectives
 */
JNIEXPORT jint JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetNumberOfObjectives
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jint result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoProblemGetNumberOfObjectives(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetNumberOfConstraints
 */
JNIEXPORT jint JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetNumberOfConstraints
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jint result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoProblemGetNumberOfConstraints(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetSmallestValuesOfInterest
 */
JNIEXPORT jdoubleArray JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetSmallestValuesOfInterest
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jdoubleArray result;

  EVOAL_GUARD(jenv, guard, NULL);
  result = coco_jni_cocoProblemGetSmallestValuesOfInterest(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetLargestValuesOfInterest
 */
JNIEXPORT jdoubleArray JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetLargestValuesOfInterest
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jdoubleArray result;

  EVOAL_GUARD(jenv, guard, NULL);
  result = coco_jni_cocoProblemGetLargestValuesOfInterest(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetNumberOfIntegerVariables
 */
JNIEXPORT jint JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetNumberOfIntegerVariables
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jint result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoProblemGetNumberOfIntegerVariables(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetLargestFValuesOfInterest
 */
JNIEXPORT jdoubleArray JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetLargestFValuesOfInterest
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jdoubleArray result;

  EVOAL_GUARD(jenv, guard, NULL);
  result = coco_jni_cocoProblemGetLargestFValuesOfInterest(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetId
 */
JNIEXPORT jstring JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetId
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jstring result;

  EVOAL_GUARD(jenv, guard, NULL);
  result = coco_jni_cocoProblemGetId(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetName
 */
JNIEXPORT jstring JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetName
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jstring result;

  EVOAL_GUARD(jenv, guard, NULL);
  result = coco_jni_cocoProblemGetName(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetEvaluations
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetEvaluations
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jlong result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoProblemGetEvaluations(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetEvaluationsConstraints
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetEvaluationsConstraints
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jlong result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoProblemGetEvaluationsConstraints(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemGetIndex
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemGetIndex
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jlong result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoProblemGetIndex(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemIsFinalTargetHit
 */
JNIEXPORT jint JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemIsFinalTargetHit
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  evoal_guard_t guard;
  jint result;

  EVOAL_GUARD(jenv, guard, 0);
  result = coco_jni_cocoProblemIsFinalTargetHit(jenv, interface_cls, jproblem_pointer);
  evoal_guard_leave(&guard);
  return result;
}
