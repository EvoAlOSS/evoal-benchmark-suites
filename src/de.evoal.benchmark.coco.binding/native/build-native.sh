#!/bin/bash
#
# Builds the native library of the binding (COCO's C code, its JNI code and the JNI functions of
#   evoal_jni_extensions.c that COCO's JNI code lacks) for the platform it
#   runs on and puts it where CocoJNI loads it from:
#   src/main/resources/de/evoal/benchmark/coco/binding/lib/<platform>/libCocoJNI.<so|dylib>
#   with <platform> linux-x86_64 or macos-aarch64. The JNI header is generated from CocoJNI.java.
#
# The CI builds both libraries (jobs binding:native-linux, on Ubuntu 22.04 so the library needs glibc
#   2.33 only, and binding:native-macos on a Mac runner, which may fail: then the committed library of
#   native/prebuilt is used, see use-prebuilt.sh). They are not committed there. Run the script
#   before a local build, otherwise the jar has no library for the platform.
#
# Needs bash, a C compiler (cc) and a JDK (javac, JAVA_HOME or javac on the path).
#
# Usage: build-native.sh
#
set -euo pipefail

HERE=$(cd "$(dirname "$0")" && pwd)
MODULE="$HERE/.."
SOURCES="$MODULE/src/main/c"
JAVA_SOURCE="$MODULE/src/main/java/de/evoal/benchmark/coco/binding/CocoJNI.java"

if [ -z "${JAVA_HOME:-}" ]; then
    if [ -x /usr/libexec/java_home ]; then
        # macOS: /usr/bin/javac is a stub
        JAVA_HOME=$(/usr/libexec/java_home)
    else
        JAVA_HOME=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
    fi
fi

case "$(uname -s)-$(uname -m)" in
    Linux-x86_64)
        PLATFORM=linux-x86_64; OS_INCLUDE=linux; LIBRARY=libCocoJNI.so; FLAGS=(-shared -fPIC) ;;
    Darwin-arm64)
        # without the install name, the library would contain the absolute path of the build, and
        #   without the minimum version, it would need the macOS version it was built on (11.0 is the
        #   first macOS on arm64)
        PLATFORM=macos-aarch64; OS_INCLUDE=darwin; LIBRARY=libCocoJNI.dylib
        FLAGS=(-dynamiclib -mmacosx-version-min=11.0 -Wl,-install_name,@rpath/libCocoJNI.dylib) ;;
    *)
        echo "Unsupported platform $(uname -s)-$(uname -m). Supported: Linux x86_64, macOS arm64" >&2
        exit 1 ;;
esac

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

# the JNI header of the Java class. The source path finds the classes it uses (CocoPlatform), which
#   have no native methods, so they add no header.
"$JAVA_HOME/bin/javac" -h "$WORK" -d "$WORK/classes" -sourcepath "$MODULE/src/main/java" "$JAVA_SOURCE"

OUTPUT="$MODULE/src/main/resources/de/evoal/benchmark/coco/binding/lib/$PLATFORM"
mkdir -p "$OUTPUT"

# -ffp-contract=off: no fused multiply-add for a*b+c. Apple clang contracts on arm64 by default,
#   GCC on x86-64 has no FMA instructions without -mfma, so without the flag the macOS library would
#   round differently from the Linux library (as for the LSGO reference values).
cc -O2 -ffp-contract=off "${FLAGS[@]}" \
   -I "$WORK" -I "$SOURCES" -I "$JAVA_HOME/include" -I "$JAVA_HOME/include/$OS_INCLUDE" \
   -o "$OUTPUT/$LIBRARY" \
   "$SOURCES/de_evoal_benchmark_coco_binding_CocoJNI.c" "$SOURCES/evoal_jni_extensions.c" -lm

echo "Built $OUTPUT/$LIBRARY (COCO $(cat "$SOURCES/VERSION"))"
