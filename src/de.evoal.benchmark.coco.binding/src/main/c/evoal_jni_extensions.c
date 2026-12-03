/*
 * JNI functions of the binding that COCO's CocoJNI.c does not implement, in its style. They call
 *   functions of COCO's public C API (coco.h), and build-native.sh compiles this file together with
 *   evoal_jni.c, which contains COCO's C code. Each call to COCO is guarded (evoal_guard.h), so a
 *   COCO error throws a CocoException. Part of the EvoAl benchmark suites (licence: see LICENSE.md
 *   of the repository).
 *
 * The functions with the prefix evoal replace COCO's functions of the same purpose, which do not
 *   release the strings they get from Java. update-coco.sh replaces CocoJNI.c with every COCO
 *   update, but never this file.
 */
#include <locale.h>

#include <jni.h>

#include "coco.h"
#include "evoal_guard.h"
#include "de_evoal_benchmark_coco_binding_CocoJNI.h"

/*
 * Class:     CocoJNI
 * Method:    cocoSuiteGetNumberOfProblems
 * Signature: (J)J
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetNumberOfProblems
(JNIEnv *jenv, jclass interface_cls, jlong jsuite_pointer) {

  coco_suite_t *suite = NULL;
  jlong result;
  evoal_guard_t guard;

  if (interface_cls == NULL) {
    jclass Exception = (*jenv)->FindClass(jenv, "java/lang/Exception");
    (*jenv)->ThrowNew(jenv, Exception, "Exception in cocoSuiteGetNumberOfProblems\n");
  }

  suite = (coco_suite_t *) jsuite_pointer;
  EVOAL_GUARD(jenv, guard, 0);
  result = (jlong) coco_suite_get_number_of_problems(suite);
  evoal_guard_leave(&guard);
  return result;
}

/*
 * Class:     CocoJNI
 * Method:    cocoSuiteGetProblemByFuncDimInst
 * Signature: (JJJJ)J
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetProblemByFuncDimInst
(JNIEnv *jenv, jclass interface_cls, jlong jsuite_pointer, jlong jfunction, jlong jdimension, jlong jinstance) {

  coco_suite_t *suite = NULL;
  coco_problem_t *problem = NULL;
  evoal_guard_t guard;

  if (interface_cls == NULL) {
    jclass Exception = (*jenv)->FindClass(jenv, "java/lang/Exception");
    (*jenv)->ThrowNew(jenv, Exception, "Exception in cocoSuiteGetProblemByFuncDimInst\n");
  }

  suite = (coco_suite_t *) jsuite_pointer;
  EVOAL_GUARD(jenv, guard, 0);
  problem = coco_suite_get_problem_by_function_dimension_instance(suite, (size_t) jfunction, (size_t) jdimension,
                                                                  (size_t) jinstance);
  evoal_guard_leave(&guard);
  if (problem == NULL)
    return 0;

  return (jlong) problem;
}

/*
 * Class:     CocoJNI
 * Method:    cocoRecommendSolution
 * Signature: (J[D)V
 */
JNIEXPORT void JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoRecommendSolution
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer, jdoubleArray jx) {

  coco_problem_t *problem = NULL;
  double *x = NULL;
  evoal_guard_t guard;

  if (interface_cls == NULL) {
    jclass Exception = (*jenv)->FindClass(jenv, "java/lang/Exception");
    (*jenv)->ThrowNew(jenv, Exception, "Exception in cocoRecommendSolution\n");
  }

  problem = (coco_problem_t *) jproblem_pointer;
  x = (*jenv)->GetDoubleArrayElements(jenv, jx, NULL);
  if (x == NULL)
    return; /* OutOfMemoryError is pending */

  evoal_guard_enter(&guard);
  if (sigsetjmp(guard.target, 0) != 0) {
    (*jenv)->ReleaseDoubleArrayElements(jenv, jx, x, JNI_ABORT);
    evoal_guard_throw(jenv, &guard);
    return;
  }
  coco_recommend_solution(problem, x);
  evoal_guard_leave(&guard);
  (*jenv)->ReleaseDoubleArrayElements(jenv, jx, x, JNI_ABORT);
}

/*
 * Sets the decimal point of the C library to '.' when the JVM loads the library. The JVM takes the
 *   C library's locale from the environment, so under e.g. de_DE COCO would write its data with
 *   decimal commas (printf) and read 0.5 in its options as 0 (sscanf). Only LC_NUMERIC changes:
 *   Java's formatting does not use the C locale, and the other categories stay as the environment
 *   sets them. The setting holds for the whole process.
 */
JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved) {

  (void) vm;
  (void) reserved;

  setlocale(LC_NUMERIC, "C");
  return JNI_VERSION_1_8;
}

/*
 * Class:     CocoJNI
 * Method:    cocoProblemFree
 * Signature: (J)V
 */
JNIEXPORT void JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoProblemFree
(JNIEnv *jenv, jclass interface_cls, jlong jproblem_pointer) {

  coco_problem_t *problem = NULL;
  evoal_guard_t guard;

  if (interface_cls == NULL) {
    jclass Exception = (*jenv)->FindClass(jenv, "java/lang/Exception");
    (*jenv)->ThrowNew(jenv, Exception, "Exception in cocoProblemFree\n");
  }

  problem = (coco_problem_t *) jproblem_pointer;
  EVOAL_GUARD(jenv, guard, );
  coco_problem_free(problem);
  evoal_guard_leave(&guard);
}

/*
 * Class:     CocoJNI
 * Method:    evoalSetLogLevel
 * Signature: (Ljava/lang/String;)V
 *
 * COCO's cocoSetLogLevel, which also releases the string (coco_set_log_level only compares it).
 */
JNIEXPORT void JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_evoalSetLogLevel
(JNIEnv *jenv, jclass interface_cls, jstring jlog_level) {

  const char *log_level;
  evoal_guard_t guard;

  if (interface_cls == NULL) {
    jclass Exception = (*jenv)->FindClass(jenv, "java/lang/Exception");
    (*jenv)->ThrowNew(jenv, Exception, "Exception in evoalSetLogLevel\n");
  }

  log_level = (*jenv)->GetStringUTFChars(jenv, jlog_level, NULL);
  if (log_level == NULL)
    return; /* OutOfMemoryError is pending */

  evoal_guard_enter(&guard);
  if (sigsetjmp(guard.target, 0) != 0) {
    (*jenv)->ReleaseStringUTFChars(jenv, jlog_level, log_level);
    evoal_guard_throw(jenv, &guard);
    return;
  }
  coco_set_log_level(log_level);
  evoal_guard_leave(&guard);
  (*jenv)->ReleaseStringUTFChars(jenv, jlog_level, log_level);
}

/*
 * Class:     CocoJNI
 * Method:    evoalGetObserver
 * Signature: (Ljava/lang/String;Ljava/lang/String;)J
 *
 * COCO's cocoGetObserver, which also releases the strings (coco_observer parses them and copies
 *   what it keeps).
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_evoalGetObserver
(JNIEnv *jenv, jclass interface_cls, jstring jobserver_name, jstring jobserver_options) {

  coco_observer_t *observer = NULL;
  const char *observer_name;
  const char *observer_options;
  evoal_guard_t guard;

  if (interface_cls == NULL) {
    jclass Exception = (*jenv)->FindClass(jenv, "java/lang/Exception");
    (*jenv)->ThrowNew(jenv, Exception, "Exception in evoalGetObserver\n");
  }

  observer_name = (*jenv)->GetStringUTFChars(jenv, jobserver_name, NULL);
  if (observer_name == NULL)
    return 0; /* OutOfMemoryError is pending */
  observer_options = (*jenv)->GetStringUTFChars(jenv, jobserver_options, NULL);
  if (observer_options == NULL) {
    (*jenv)->ReleaseStringUTFChars(jenv, jobserver_name, observer_name);
    return 0;
  }

  evoal_guard_enter(&guard);
  if (sigsetjmp(guard.target, 0) != 0) {
    (*jenv)->ReleaseStringUTFChars(jenv, jobserver_options, observer_options);
    (*jenv)->ReleaseStringUTFChars(jenv, jobserver_name, observer_name);
    evoal_guard_throw(jenv, &guard);
    return 0;
  }
  observer = coco_observer(observer_name, observer_options);
  evoal_guard_leave(&guard);

  (*jenv)->ReleaseStringUTFChars(jenv, jobserver_options, observer_options);
  (*jenv)->ReleaseStringUTFChars(jenv, jobserver_name, observer_name);
  return (jlong) observer;
}

/*
 * Class:     CocoJNI
 * Method:    evoalGetSuite
 * Signature: (Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)J
 *
 * COCO's cocoGetSuite, which also releases the strings (coco_suite parses them and copies what it
 *   keeps).
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_evoalGetSuite
(JNIEnv *jenv, jclass interface_cls, jstring jsuite_name, jstring jsuite_instance, jstring jsuite_options) {

  coco_suite_t *suite = NULL;
  const char *suite_name;
  const char *suite_instance;
  const char *suite_options;
  evoal_guard_t guard;

  if (interface_cls == NULL) {
    jclass Exception = (*jenv)->FindClass(jenv, "java/lang/Exception");
    (*jenv)->ThrowNew(jenv, Exception, "Exception in evoalGetSuite\n");
  }

  suite_name = (*jenv)->GetStringUTFChars(jenv, jsuite_name, NULL);
  if (suite_name == NULL)
    return 0; /* OutOfMemoryError is pending */
  suite_instance = (*jenv)->GetStringUTFChars(jenv, jsuite_instance, NULL);
  if (suite_instance == NULL) {
    (*jenv)->ReleaseStringUTFChars(jenv, jsuite_name, suite_name);
    return 0;
  }
  suite_options = (*jenv)->GetStringUTFChars(jenv, jsuite_options, NULL);
  if (suite_options == NULL) {
    (*jenv)->ReleaseStringUTFChars(jenv, jsuite_instance, suite_instance);
    (*jenv)->ReleaseStringUTFChars(jenv, jsuite_name, suite_name);
    return 0;
  }

  evoal_guard_enter(&guard);
  if (sigsetjmp(guard.target, 0) != 0) {
    (*jenv)->ReleaseStringUTFChars(jenv, jsuite_options, suite_options);
    (*jenv)->ReleaseStringUTFChars(jenv, jsuite_instance, suite_instance);
    (*jenv)->ReleaseStringUTFChars(jenv, jsuite_name, suite_name);
    evoal_guard_throw(jenv, &guard);
    return 0;
  }
  suite = coco_suite(suite_name, suite_instance, suite_options);
  evoal_guard_leave(&guard);

  (*jenv)->ReleaseStringUTFChars(jenv, jsuite_options, suite_options);
  (*jenv)->ReleaseStringUTFChars(jenv, jsuite_instance, suite_instance);
  (*jenv)->ReleaseStringUTFChars(jenv, jsuite_name, suite_name);
  return (jlong) suite;
}
