#!/bin/bash
#
# Tests the checks of the native build without building the binding:
#
# - check-library.sh with tiny shared libraries that export a function for every native method of
#   CocoJNI.java: it must accept a correct library and reject a library with a missing export, one
#   with an extra export, one of the wrong architecture (a library of the other architecture, on
#   macOS an x86_64 library) and, on aarch64, one with a fused multiply-add instruction. The libraries
#   are built with the C compiler of the machine (cc) and, on Linux x86_64, with the cross compiler
#   aarch64-linux-gnu-gcc.
# - check-guards.sh on copies of the C sources in a temporary folder: it must reject a JNI function of
#   COCO's JNI code without a guard and one with a guard in both evoal_jni.c and
#   evoal_jni_extensions.c, and accept the real files.
#
# Without the cross compiler on Linux x86_64, the cases of linux-aarch64 skip with a message. With
#   --require-cross they fail instead, so that the CI job of the cross build cannot skip them.
#
# Needs bash, a C compiler (cc, aarch64-linux-gnu-gcc or both) and what check-library.sh and
#   check-guards.sh need.
#
# Usage: check-library-test.sh [--require-cross]
#
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
SOURCES="$HERE/../src/main/c"
JAVA_SOURCE="$HERE/../src/main/java/de/evoal/benchmark/coco/binding/CocoJNI.java"
PREFIX=Java_de_evoal_benchmark_coco_binding_CocoJNI_
CROSS_CC=aarch64-linux-gnu-gcc

REQUIRE_CROSS=false
case "$*" in
    "") ;;
    --require-cross) REQUIRE_CROSS=true ;;
    *)
        echo "Usage: $0 [--require-cross]" >&2
        exit 1 ;;
esac

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

FAILURES=0
PASSED=0
SKIPPED=0

# expect_failure <case> <part of the message> <command...>: the command fails with the message
expect_failure() {
    local output
    if output=$("${@:3}" 2>&1); then
        echo "FAILED $1: the check accepted it" >&2
        FAILURES=$((FAILURES + 1))
    elif ! grep -q -F -e "$2" <<< "$output"; then
        echo "FAILED $1: unexpected message: $output" >&2
        FAILURES=$((FAILURES + 1))
    else
        echo "ok $1"
        PASSED=$((PASSED + 1))
    fi
}

# expect_success <case> <command...>: the command passes
expect_success() {
    local output
    if output=$("${@:2}" 2>&1); then
        echo "ok $1"
        PASSED=$((PASSED + 1))
    else
        echo "FAILED $1: the check rejected it: $output" >&2
        FAILURES=$((FAILURES + 1))
    fi
}

# skip <cases> <reason>: fails instead with --require-cross
skip() {
    if [ "$REQUIRE_CROSS" = true ]; then
        echo "FAILED $1: $2 (--require-cross)" >&2
        FAILURES=$((FAILURES + 1))
    else
        echo "skipped $1: $2"
        SKIPPED=$((SKIPPED + 1))
    fi
}

# the native methods of CocoJNI.java, read as check-library.sh reads them
NATIVES=$(grep -oE 'native [][A-Za-z0-9_<>]+ [A-Za-z0-9_]+\(' "$JAVA_SOURCE" \
    | sed -E 's/.* ([A-Za-z0-9_]+)\($/\1/' | LC_ALL=C sort)
if [ -z "$NATIVES" ]; then
    echo "No native methods found in $JAVA_SOURCE" >&2
    exit 1
fi
FIRST_NATIVE=$(head -n 1 <<< "$NATIVES")

# source_file <file> <variant: correct, missing, extra or fused>: a C file with a function for every native
#   method (missing: without the first, extra: with one more), and a call of puts, so that a Linux
#   library needs a glibc symbol version as the real one does
source_file() {
    local name
    {
        echo '#include <stdio.h>'
        echo 'void evoal_test_print(void) { puts("check-library-test"); }'
        while read -r name; do
            if [ "$2" != missing ] || [ "$name" != "$FIRST_NATIVE" ]; then
                echo "void ${PREFIX}${name}(void) { }"
            fi
        done <<< "$NATIVES"
        if [ "$2" = extra ]; then
            echo "void ${PREFIX}evoalNotANativeMethod(void) { }"
        fi
        if [ "$2" = fused ]; then
            # a fused multiply-add instruction on aarch64, whatever -ffp-contract says
            echo 'double evoal_test_fused(double a, double b, double c) { return __builtin_fma(a, b, c); }'
        fi
    } > "$1"
}

# library <compiler> <platform> <variant> [flags...]: builds the library of the variant and prints its
#   path
library() {
    local file="$WORK/$2-$3"
    source_file "$file.c" "$3"
    case "$2" in
        macos-*)
            "$1" -O2 -ffp-contract=off -dynamiclib "${@:4}" -o "$file.dylib" "$file.c"
            echo "$file.dylib" ;;
        *)
            "$1" -O2 -ffp-contract=off -shared -fPIC "${@:4}" -o "$file.so" "$file.c"
            echo "$file.so" ;;
    esac
}

check_library() {
    bash "$HERE/check-library.sh" "$@"
}

# the cases of check-library.sh for a platform: test_platform <compiler> <platform> <other platform>
test_platform() {
    local cc=$1 platform=$2 other=$3
    expect_success "$platform: a correct library" \
        check_library "$platform" "$(library "$cc" "$platform" correct)"
    expect_failure "$platform: a missing export" "and the exported JNI functions (>) differ" \
        check_library "$platform" "$(library "$cc" "$platform" missing)"
    expect_failure "$platform: an extra export" "and the exported JNI functions (>) differ" \
        check_library "$platform" "$(library "$cc" "$platform" extra)"
    if [ "$platform" = macos-aarch64 ]; then
        # an x86_64 library, which Apple clang builds as well
        expect_failure "$platform: an x86_64 library" "not a 64-bit Mach-O dynamic library for arm64" \
            check_library "$platform" "$(library "$cc" "$platform" x86_64 -arch x86_64)"
    else
        # check-library.sh names x86_64 as x86-64
        local architecture=${other#linux-}
        expect_failure "$platform: a library checked as $other" \
            "not a 64-bit ELF shared object for ${architecture/_/-}" \
            check_library "$other" "$WORK/$platform-correct.so"
    fi
    case "$platform" in
        *-aarch64)
            expect_failure "$platform: a fused multiply-add instruction" "fused multiply-add instructions" \
                check_library "$platform" "$(library "$cc" "$platform" fused)" ;;
    esac
}

MACHINE="$(uname -s)-$(uname -m)"
case "$MACHINE" in
    Linux-x86_64) NATIVE=linux-x86_64; OTHER=linux-aarch64 ;;
    Linux-aarch64 | Linux-arm64) NATIVE=linux-aarch64; OTHER=linux-x86_64 ;;
    Darwin-arm64) NATIVE=macos-aarch64; OTHER=none ;;
    *)
        echo "Unsupported platform $MACHINE. Supported: Linux x86_64, Linux arm64, macOS arm64" >&2
        exit 1 ;;
esac

# check-library.sh with the compiler of the machine
if command -v cc > /dev/null; then
    test_platform cc "$NATIVE" "$OTHER"
else
    echo "skipped $NATIVE: no C compiler cc"
    SKIPPED=$((SKIPPED + 1))
fi

# check-library.sh with the cross compiler for linux-aarch64
if [ "$NATIVE" = linux-x86_64 ]; then
    if command -v "$CROSS_CC" > /dev/null; then
        test_platform "$CROSS_CC" linux-aarch64 linux-x86_64
    else
        skip linux-aarch64 \
            "no cross compiler $CROSS_CC (the packages gcc-aarch64-linux-gnu and binutils-aarch64-linux-gnu)"
    fi
elif [ "$REQUIRE_CROSS" = true ]; then
    echo "FAILED linux-aarch64: --require-cross needs Linux x86_64, not $MACHINE" >&2
    FAILURES=$((FAILURES + 1))
fi

if [ "$PASSED" -eq 0 ] && [ "$FAILURES" -eq 0 ]; then
    echo "FAILED check-library.sh: no C compiler, so no library could be built" >&2
    FAILURES=$((FAILURES + 1))
fi

# check-guards.sh: copy <case> copies the C sources that it reads
copy() {
    mkdir -p "$WORK/$1"
    cp "$SOURCES/de_evoal_benchmark_coco_binding_CocoJNI.c" "$SOURCES/evoal_jni.c" \
        "$SOURCES/evoal_jni_extensions.c" "$WORK/$1/"
}

expect_success "check-guards.sh: the real files" bash "$HERE/check-guards.sh" "$SOURCES"

# the first guard of evoal_jni.c, a line 'JNIEXPORT <type> JNICALL Java_...'
GUARD=$(grep -m 1 -E "^JNIEXPORT [A-Za-z]* JNICALL ${PREFIX}[A-Za-z0-9_]*" "$SOURCES/evoal_jni.c" || true)
GUARDED=$(grep -o -E "${PREFIX}[A-Za-z0-9_]*" <<< "$GUARD" | sed "s/^$PREFIX//" || true)
if [ -z "$GUARDED" ]; then
    echo "FAILED check-guards.sh: no guard found in evoal_jni.c" >&2
    FAILURES=$((FAILURES + 1))
else
    copy no-guard
    # the guard becomes a comment
    awk -v guard="$GUARD" '$0 == guard { print "// " $0; next } { print }' "$SOURCES/evoal_jni.c" \
        > "$WORK/no-guard/evoal_jni.c"
    if cmp -s "$SOURCES/evoal_jni.c" "$WORK/no-guard/evoal_jni.c"; then
        echo "FAILED check-guards.sh: the guard of $GUARDED could not be removed" >&2
        FAILURES=$((FAILURES + 1))
    else
        expect_failure "check-guards.sh: $GUARDED without a guard" \
            "Without a guard: $GUARDED. Defined twice: none." bash "$HERE/check-guards.sh" "$WORK/no-guard"
    fi

    copy two-guards
    echo "$GUARD" >> "$WORK/two-guards/evoal_jni_extensions.c"
    expect_failure "check-guards.sh: $GUARDED with a guard in both files" \
        "Without a guard: none. Defined twice: $GUARDED." bash "$HERE/check-guards.sh" "$WORK/two-guards"
fi

if [ "$FAILURES" -gt 0 ]; then
    echo "$FAILURES checks of check-library.sh and check-guards.sh failed ($PASSED passed," \
         "$SKIPPED skipped)" >&2
    exit 1
fi
echo "All checks of check-library.sh and check-guards.sh work ($PASSED passed, $SKIPPED skipped)"
