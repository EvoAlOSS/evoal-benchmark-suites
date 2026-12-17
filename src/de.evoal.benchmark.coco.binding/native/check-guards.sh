#!/bin/bash
#
# Checks the guards of COCO's JNI functions in the C sources of the binding: every JNI function of
#   COCO's JNI code (de_evoal_benchmark_coco_binding_CocoJNI.c) is renamed and renamed back in
#   evoal_jni.c, and exactly one of evoal_jni.c and evoal_jni_extensions.c defines its guard, so that
#   a JNI function of a new COCO release cannot stay unguarded. build-native.sh runs it before the
#   build, check-library-test.sh tests it on copies of the files.
#
# Needs bash, grep, sed, sort, comm and diff.
#
# Usage: check-guards.sh <folder of the C sources, e.g. src/main/c>
#
set -euo pipefail

if [ $# -ne 1 ]; then
    echo "Usage: $0 <folder of the C sources>" >&2
    exit 1
fi

SOURCES=$1

# every JNI function of COCO's JNI code is renamed and renamed back in evoal_jni.c, and exactly one of
#   evoal_jni.c and evoal_jni_extensions.c defines its guard, otherwise a COCO error in it would end
#   the process (or the linker would find it twice)
jni_names() {
    { grep -h -o "$1"'Java_de_evoal_benchmark_coco_binding_CocoJNI_[A-Za-z0-9_]*' "${@:2}" || true; } \
        | sed 's/.*Java_de_evoal_benchmark_coco_binding_CocoJNI_//' | LC_ALL=C sort
}
JNIEXPORT_LINE='^JNIEXPORT [A-Za-z]* JNICALL '
COCO_FUNCTIONS=$(jni_names "$JNIEXPORT_LINE" "$SOURCES/de_evoal_benchmark_coco_binding_CocoJNI.c")
if [ -z "$COCO_FUNCTIONS" ]; then
    echo "No JNI functions found in COCO's JNI code (one line 'JNIEXPORT <type> JNICALL Java_...' each)," \
         "so the guards cannot be checked" >&2
    exit 1
fi
for pattern in '^#define ' '^#undef '; do
    if [ "$(jni_names "$pattern" "$SOURCES/evoal_jni.c")" != "$COCO_FUNCTIONS" ]; then
        echo "The JNI functions of COCO's JNI code and the lines '$pattern' of evoal_jni.c differ:" >&2
        diff <(echo "$COCO_FUNCTIONS") <(jni_names "$pattern" "$SOURCES/evoal_jni.c") >&2 || true
        exit 1
    fi
done
GUARDS=$(jni_names "$JNIEXPORT_LINE" "$SOURCES/evoal_jni.c" "$SOURCES/evoal_jni_extensions.c")
UNGUARDED=$(LC_ALL=C comm -23 <(echo "$COCO_FUNCTIONS") <(echo "$GUARDS" | uniq) | tr '\n' ' ' | sed 's/ $//')
TWICE=$(echo "$GUARDS" | uniq -d | tr '\n' ' ' | sed 's/ $//')
if [ -n "$UNGUARDED" ] || [ -n "$TWICE" ]; then
    echo "Every JNI function of COCO's JNI code needs exactly one guard in evoal_jni.c or" \
         "evoal_jni_extensions.c. Without a guard: ${UNGUARDED:-none}. Defined twice: ${TWICE:-none}." >&2
    exit 1
fi
