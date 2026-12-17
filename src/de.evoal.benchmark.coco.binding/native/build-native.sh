#!/bin/bash
#
# Builds the native library of the binding (COCO's C code, its JNI code behind the guards of
#   evoal_jni.c with the binding's runtime evoal_coco_runtime.c, and the JNI functions of
#   evoal_jni_extensions.c) and puts it where CocoJNI loads it from:
#   src/main/resources/de/evoal/benchmark/coco/binding/lib/<platform>/libCocoJNI.<so|dylib>
#   with <platform> linux-x86_64, linux-aarch64 or macos-aarch64. The JNI header is generated from
#   CocoJNI.java. Without an argument the script builds for the machine it runs on. The argument
#   linux-aarch64 on Linux x86_64 cross-compiles with aarch64-linux-gnu-gcc (Debian and Ubuntu: the
#   packages gcc-aarch64-linux-gnu and binutils-aarch64-linux-gnu). The JDK's JNI headers are the
#   same for both architectures.
#
# Before the build, check-guards.sh checks that every JNI function of COCO's JNI code is renamed and
#   renamed back in evoal_jni.c and that exactly one of evoal_jni.c and evoal_jni_extensions.c
#   defines its guard, so that a JNI function of a new COCO release cannot stay unguarded. After the
#   build, check-library.sh checks the library (file format, exports, no fused multiply-add
#   instructions on aarch64, the glibc version on Linux). Only a library that passes replaces the
#   one in the folder. check-library-test.sh tests both checks.
#
# The CI builds the three libraries (jobs binding:native-linux and binding:native-linux-aarch64 on
#   Ubuntu 22.04, so the libraries need an old glibc only, and binding:native-macos on a Mac runner,
#   which may fail: then the committed library of native/prebuilt is used, see use-prebuilt.sh). They
#   are not committed there. Run the script before a local build, otherwise the jar has no library
#   for the platform.
#
# Needs bash, a C compiler (cc, or aarch64-linux-gnu-gcc for the cross build), a JDK (javac,
#   JAVA_HOME or javac on the path) and what check-guards.sh and check-library.sh need.
#
# Usage: build-native.sh [linux-x86_64 | linux-aarch64 | macos-aarch64]
#
set -euo pipefail

HERE=$(cd "$(dirname "$0")" && pwd)
MODULE="$HERE/.."
SOURCES="$MODULE/src/main/c"
JAVA_SOURCE="$MODULE/src/main/java/de/evoal/benchmark/coco/binding/CocoJNI.java"

if [ $# -gt 1 ]; then
    echo "Usage: $0 [linux-x86_64 | linux-aarch64 | macos-aarch64]" >&2
    exit 1
fi

if [ -z "${JAVA_HOME:-}" ]; then
    if [ -x /usr/libexec/java_home ]; then
        # macOS: /usr/bin/javac is a stub
        JAVA_HOME=$(/usr/libexec/java_home)
    else
        JAVA_HOME=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
    fi
fi

MACHINE="$(uname -s)-$(uname -m)"
case "$MACHINE" in
    Linux-x86_64) NATIVE=linux-x86_64 ;;
    Linux-aarch64 | Linux-arm64) NATIVE=linux-aarch64 ;;
    Darwin-arm64) NATIVE=macos-aarch64 ;;
    *)
        echo "Unsupported platform $MACHINE. Supported: Linux x86_64, Linux arm64, macOS arm64" >&2
        exit 1 ;;
esac
PLATFORM=${1:-$NATIVE}

# -ffp-contract=off: no fused multiply-add for a*b+c. Apple clang and GCC for aarch64 contract it by
#   default, GCC on x86-64 has no FMA instructions without -mfma, so without the flag the arm64
#   libraries would round differently from the Linux x86_64 library (as for the LSGO reference
#   values). -fsigned-char: char is unsigned on Linux aarch64 but signed on x86-64 and macOS arm64, so
#   the three libraries treat COCO's characters alike.
case "$PLATFORM on $NATIVE" in
    "linux-x86_64 on linux-x86_64")
        CC=cc; OS_INCLUDE=linux; LIBRARY=libCocoJNI.so; FLAGS=(-shared -fPIC) ;;
    "linux-aarch64 on linux-aarch64")
        CC=cc; OS_INCLUDE=linux; LIBRARY=libCocoJNI.so; FLAGS=(-shared -fPIC -fsigned-char) ;;
    "linux-aarch64 on linux-x86_64")
        CC=aarch64-linux-gnu-gcc; OS_INCLUDE=linux; LIBRARY=libCocoJNI.so; FLAGS=(-shared -fPIC -fsigned-char)
        if ! command -v "$CC" > /dev/null; then
            echo "The cross build for linux-aarch64 needs $CC (e.g. the packages gcc-aarch64-linux-gnu and" \
                 "binutils-aarch64-linux-gnu)" >&2
            exit 1
        fi ;;
    "macos-aarch64 on macos-aarch64")
        # without the install name, the library would contain the absolute path of the build, and
        #   without the minimum version, it would need the macOS version it was built on (11.0 is the
        #   first macOS on arm64)
        CC=cc; OS_INCLUDE=darwin; LIBRARY=libCocoJNI.dylib
        FLAGS=(-dynamiclib -mmacosx-version-min=11.0 -Wl,-install_name,@rpath/libCocoJNI.dylib) ;;
    *)
        echo "Cannot build for $PLATFORM on $MACHINE. Supported: the platform of the machine, and" \
             "linux-aarch64 on Linux x86_64" >&2
        exit 1 ;;
esac

# the guards of COCO's JNI functions
bash "$HERE/check-guards.sh" "$SOURCES"

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

# the JNI header of the Java class. The source path finds the classes it uses (CocoPlatform), which
#   have no native methods, so they add no header.
"$JAVA_HOME/bin/javac" -h "$WORK" -d "$WORK/classes" -sourcepath "$MODULE/src/main/java" "$JAVA_SOURCE"

"$CC" -O2 -ffp-contract=off "${FLAGS[@]}" \
   -I "$WORK" -I "$SOURCES" -I "$JAVA_HOME/include" -I "$JAVA_HOME/include/$OS_INCLUDE" \
   -o "$WORK/$LIBRARY" \
   "$SOURCES/evoal_jni.c" "$SOURCES/evoal_jni_extensions.c" -lm

bash "$HERE/check-library.sh" "$PLATFORM" "$WORK/$LIBRARY"

OUTPUT="$MODULE/src/main/resources/de/evoal/benchmark/coco/binding/lib/$PLATFORM"
mkdir -p "$OUTPUT"
cp "$WORK/$LIBRARY" "$OUTPUT/$LIBRARY"
echo "Built $OUTPUT/$LIBRARY (COCO $(cat "$SOURCES/VERSION"))"
