/*
 * Copyright (c) 2013-2024 by the NumBBO/CoCO team. See AUTHORS file and remarks below for
 *   exceptions and more details.
 *
 * Distributed under the 3-clause BSD License:
 *
 * Redistribution and use in source and binary forms of the software as well as documentation, with
 * or without modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this list of conditions
 *   and the following disclaimer.
 *
 * 2. Redistributions in binary form must reproduce the above copyright notice, this list of
 *   conditions and the following disclaimer in the documentation and/or other materials provided
 *   with the distribution.
 *
 * 3. The names of the contributors may not be used to endorse or promote products derived from this
 *   software without specific prior written permission.
 *
 * THIS SOFTWARE AND DOCUMENTATION IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF
 * MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE
 * COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL,
 * EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE
 * GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON
 * ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR
 * OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE AND DOCUMENTATION, EVEN IF ADVISED
 * OF THE POSSIBILITY OF SUCH DAMAGE.
 */

/*
 * The binding's COCO runtime, derived from COCO's src/coco_runtime_c.c of COCO 2.8.4
 *   (numbbo/coco-experiment), which says that language bindings may replace it. Changes of the
 *   EvoAl benchmark suites: inside a guarded JNI call (evoal_guard.h), coco_error keeps the message
 *   and jumps back to the guard, which throws it as a CocoException, instead of ending the process.
 *   Outside of guarded calls it ends the process as COCO's does. The guard functions are new. The
 *   other functions are COCO's.
 *
 * update-coco.sh leaves COCO's runtime out of coco.c, and evoal_jni.c includes this file after
 *   coco.c: it uses coco.c's static coco_log_level.
 */

#include <stdio.h>
#include <stdlib.h>
#include <stdarg.h>
#include <string.h>

#include "evoal_guard.h"

/*
 * The class of the exception that the guards throw.
 */
#define EVOAL_COCO_EXCEPTION "de/evoal/benchmark/coco/binding/CocoException"

/*
 * The size of the buffer of COCO's message, including the terminating zero. Longer messages are
 *   cut.
 */
#define EVOAL_MESSAGE_SIZE 1024

_Thread_local evoal_guard_t *evoal_guard_current = NULL;

/*
 * COCO's message of the last error of the current thread.
 */
static _Thread_local char evoal_coco_error_message[EVOAL_MESSAGE_SIZE];

void coco_error(const char *message, ...) {
  va_list args;

  if (evoal_guard_current != NULL) {
    va_start(args, message);
    vsnprintf(evoal_coco_error_message, sizeof(evoal_coco_error_message), message, args);
    va_end(args);
    siglongjmp(evoal_guard_current->target, 1);
  }

  fprintf(stderr, "COCO FATAL ERROR: ");
  va_start(args, message);
  vfprintf(stderr, message, args);
  va_end(args);
  fprintf(stderr, "\n");
  exit(EXIT_FAILURE);
}

void coco_warning(const char *message, ...) {
  va_list args;

  if (coco_log_level >= COCO_WARNING) {
    fprintf(stderr, "COCO WARNING: ");
    va_start(args, message);
    vfprintf(stderr, message, args);
    va_end(args);
    fprintf(stderr, "\n");
  }
}

void coco_info(const char *message, ...) {
  va_list args;

  if (coco_log_level >= COCO_INFO) {
    fprintf(stdout, "COCO INFO: ");
    va_start(args, message);
    vfprintf(stdout, message, args);
    va_end(args);
    fprintf(stdout, "\n");
    fflush(stdout);
  }
}

/**
 * A function similar to coco_info that prints only the given message without any prefix and without
 * adding a new line.
 */
void coco_info_partial(const char *message, ...) {
  va_list args;

  if (coco_log_level >= COCO_INFO) {
    va_start(args, message);
    vfprintf(stdout, message, args);
    va_end(args);
    fflush(stdout);
  }
}

void coco_debug(const char *message, ...) {
  va_list args;

  if (coco_log_level >= COCO_DEBUG) {
    fprintf(stdout, "COCO DEBUG: ");
    va_start(args, message);
    vfprintf(stdout, message, args);
    va_end(args);
    fprintf(stdout, "\n");
    fflush(stdout);
  }
}

void *coco_allocate_memory(const size_t size) {
  void *data;
  if (size == 0) {
    coco_error("coco_allocate_memory() called with 0 size.");
    return NULL; /* never reached */
  }
  data = malloc(size);
  if (data == NULL)
    coco_error("coco_allocate_memory() failed.");
  return data;
}

void coco_free_memory(void *data) {
  free(data);
}

void evoal_guard_enter(evoal_guard_t *guard) {
  guard->previous = evoal_guard_current;
  evoal_guard_current = guard;
}

void evoal_guard_leave(evoal_guard_t *guard) {
  evoal_guard_current = guard->previous;
}

/*
 * The length of the valid UTF-8 sequence of at most 3 bytes at the start of the text, or 0. Java's
 *   modified UTF-8 encodes characters beyond U+FFFF differently, so 4-byte sequences count as
 *   invalid, as do overlong forms and surrogates.
 */
static size_t evoal_utf8_sequence_length(const unsigned char *text) {
  const unsigned char first = text[0];

  if (first >= 0x01 && first <= 0x7F)
    return 1;
  if (first >= 0xC2 && first <= 0xDF)
    return (text[1] >= 0x80 && text[1] <= 0xBF) ? 2 : 0;
  if (first >= 0xE0 && first <= 0xEF) {
    const unsigned char lowest = (first == 0xE0) ? 0xA0 : 0x80;
    const unsigned char highest = (first == 0xED) ? 0x9F : 0xBF;
    if (text[1] >= lowest && text[1] <= highest && text[2] >= 0x80 && text[2] <= 0xBF)
      return 3;
  }
  return 0;
}

/*
 * Makes the message valid modified UTF-8 for ThrowNew, in place: every byte that is not part of a
 *   valid sequence becomes '?' (strerror can be localised in another encoding, and the buffer can
 *   cut a sequence), and the white space at the end goes (COCO ends some messages with "\n ").
 */
static void evoal_sanitise_message(char *message) {
  const unsigned char *in = (const unsigned char *) message;
  char *out = message;
  size_t length;

  while (*in != 0) {
    length = evoal_utf8_sequence_length(in);
    if (length == 0) {
      *out++ = '?';
      in++;
    } else {
      memmove(out, in, length);
      out += length;
      in += length;
    }
  }
  while (out > message && (out[-1] == ' ' || out[-1] == '\n' || out[-1] == '\r' || out[-1] == '\t'))
    out--;
  *out = 0;
}

void evoal_guard_throw(JNIEnv *jenv, evoal_guard_t *guard) {
  jclass exception_class;

  evoal_guard_leave(guard);
  if ((*jenv)->ExceptionCheck(jenv))
    return; /* the exception of the JNI function stays */

  evoal_sanitise_message(evoal_coco_error_message);
  exception_class = (*jenv)->FindClass(jenv, EVOAL_COCO_EXCEPTION);
  if (exception_class == NULL)
    return; /* NoClassDefFoundError is pending */
  (*jenv)->ThrowNew(jenv, exception_class, evoal_coco_error_message);
  (*jenv)->DeleteLocalRef(jenv, exception_class);
}
