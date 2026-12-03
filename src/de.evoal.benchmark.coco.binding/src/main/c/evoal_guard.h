/*
 * The guards of the binding's JNI functions. COCO reports every error through coco_error, which
 *   ends the process in COCO's runtime. The binding's runtime (evoal_coco_runtime.c) jumps back to
 *   the innermost guard of the current thread instead, and the guard throws the error as a
 *   de.evoal.benchmark.coco.binding.CocoException and returns from the JNI function. Part of the
 *   EvoAl benchmark suites (licence: see LICENSE.md of the repository).
 *
 * A guarded JNI function:
 *
 *   evoal_guard_t guard;
 *
 *   EVOAL_GUARD(jenv, guard, 0);
 *   result = <the call to COCO>;
 *   evoal_guard_leave(&guard);
 *   return result;
 *
 * The jump returns into the function that called sigsetjmp, so EVOAL_GUARD is a macro and not a
 *   function. Locals that the function changes after EVOAL_GUARD must not be read after a jump (or
 *   they have to be volatile): set what the function needs after a jump, e.g. strings to release,
 *   before EVOAL_GUARD. A jump skips everything between the call of coco_error and the guard, so
 *   no JNI resources that block the JVM (Get*Critical) may be held across a call to COCO.
 */
#ifndef EVOAL_GUARD_H
#define EVOAL_GUARD_H

#include <setjmp.h>

#include <jni.h>

#define EVOAL_HIDDEN __attribute__((visibility("hidden")))

/*
 * A guard on the stack of a JNI function. The guards of a thread form a stack through previous.
 */
typedef struct evoal_guard_s {
  sigjmp_buf target;
  struct evoal_guard_s *previous;
} evoal_guard_t;

/*
 * The innermost guard of the current thread, or NULL outside of guarded calls.
 */
extern _Thread_local evoal_guard_t *evoal_guard_current EVOAL_HIDDEN;

/*
 * Makes the guard the innermost guard of the current thread.
 */
EVOAL_HIDDEN void evoal_guard_enter(evoal_guard_t *guard);

/*
 * Makes the guard's previous guard the innermost guard of the current thread again.
 */
EVOAL_HIDDEN void evoal_guard_leave(evoal_guard_t *guard);

/*
 * After a jump: leaves the guard and throws COCO's message as a CocoException, unless an exception
 *   is pending already.
 */
EVOAL_HIDDEN void evoal_guard_throw(JNIEnv *jenv, evoal_guard_t *guard);

/*
 * Enters the guard. After a COCO error the calling function throws it and returns the given value
 *   (nothing for a void function: EVOAL_GUARD(jenv, guard, )). sigsetjmp does not save the signal
 *   mask, which would cost a system call per guarded call on macOS.
 */
#define EVOAL_GUARD(jenv, guard, error_value) \
  evoal_guard_enter(&(guard)); \
  if (sigsetjmp((guard).target, 0) != 0) { \
    evoal_guard_throw((jenv), &(guard)); \
    return error_value; \
  }

#endif
