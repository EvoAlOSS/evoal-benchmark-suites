/*
 * JNI functions of the binding that COCO's CocoJNI.c does not implement, in its style. They call
 *   functions of COCO's public C API (coco.h), and build-native.sh compiles this file together with
 *   CocoJNI.c, which contains COCO's C code. Part of the EvoAl benchmark suites (licence: see
 *   LICENSE.md of the repository).
 */
#include <jni.h>

#include "coco.h"
#include "de_evoal_benchmark_coco_binding_CocoJNI.h"

/*
 * Class:     CocoJNI
 * Method:    cocoSuiteGetNumberOfProblems
 * Signature: (J)J
 */
JNIEXPORT jlong JNICALL Java_de_evoal_benchmark_coco_binding_CocoJNI_cocoSuiteGetNumberOfProblems
(JNIEnv *jenv, jclass interface_cls, jlong jsuite_pointer) {

  coco_suite_t *suite = NULL;

  if (interface_cls == NULL) {
    jclass Exception = (*jenv)->FindClass(jenv, "java/lang/Exception");
    (*jenv)->ThrowNew(jenv, Exception, "Exception in cocoSuiteGetNumberOfProblems\n");
  }

  suite = (coco_suite_t *) jsuite_pointer;
  return (jlong) coco_suite_get_number_of_problems(suite);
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

  if (interface_cls == NULL) {
    jclass Exception = (*jenv)->FindClass(jenv, "java/lang/Exception");
    (*jenv)->ThrowNew(jenv, Exception, "Exception in cocoSuiteGetProblemByFuncDimInst\n");
  }

  suite = (coco_suite_t *) jsuite_pointer;
  problem = coco_suite_get_problem_by_function_dimension_instance(suite, (size_t) jfunction, (size_t) jdimension,
                                                                  (size_t) jinstance);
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

  if (interface_cls == NULL) {
    jclass Exception = (*jenv)->FindClass(jenv, "java/lang/Exception");
    (*jenv)->ThrowNew(jenv, Exception, "Exception in cocoRecommendSolution\n");
  }

  problem = (coco_problem_t *) jproblem_pointer;
  x = (*jenv)->GetDoubleArrayElements(jenv, jx, NULL);
  coco_recommend_solution(problem, x);
  (*jenv)->ReleaseDoubleArrayElements(jenv, jx, x, JNI_ABORT);
}
