#!/bin/bash
#
# Checks a native library of the binding that build-native.sh built, so that a wrong library fails the
#   build instead of a run. The CI never loads the linux-aarch64 library, and JNI binds lazily, so a
#   missing function would only show when Java calls it.
#
# - The file format: a 64-bit ELF shared object for x86-64 or aarch64 (linux-x86_64, linux-aarch64),
#   a 64-bit Mach-O dynamic library for arm64 (macos-aarch64), read with od.
# - The exports: the exported functions Java_de_evoal_benchmark_coco_binding_CocoJNI_* are exactly
#   the native methods of CocoJNI.java (nm).
# - No fused multiply-add instructions on aarch64 (objdump -d or otool -tv): build-native.sh compiles
#   with -ffp-contract=off, so that the libraries do the arithmetic of the Linux x86_64 library (GCC on
#   x86-64 emits no fused multiply-add without -mfma).
# - Linux: prints the newest glibc symbol version that the library needs (objdump -T).
#
# The library of linux-aarch64 is read with the tools of aarch64-linux-gnu-binutils if they are on the
#   path (a cross build), otherwise with objdump and nm of the machine.
#
# Needs bash, od, nm and objdump (binutils, Linux) or otool (Xcode command line tools, macOS).
#
# Usage: check-library.sh <platform: linux-x86_64, linux-aarch64 or macos-aarch64> <library file>
#
set -euo pipefail

if [ $# -ne 2 ]; then
    echo "Usage: $0 <platform> <library file>" >&2
    exit 1
fi

PLATFORM=$1
LIBRARY=$2
HERE=$(cd "$(dirname "$0")" && pwd)
JAVA_SOURCE="$HERE/../src/main/java/de/evoal/benchmark/coco/binding/CocoJNI.java"
PREFIX=Java_de_evoal_benchmark_coco_binding_CocoJNI_

fail() {
    echo "$LIBRARY: $1" >&2
    exit 1
}

[ -f "$LIBRARY" ] || fail "the library is missing"

# the tools that read the library
binutils() {
    if command -v "aarch64-linux-gnu-$1" > /dev/null; then
        echo "aarch64-linux-gnu-$1"
    else
        echo "$1"
    fi
}
case "$PLATFORM" in
    linux-x86_64)
        # e_ident (ELF, 64-bit, little endian), e_type ET_DYN, e_machine EM_X86_64
        EXPECTED_HEADER="7f 45 4c 46 02 01 ?? ?? ?? ?? ?? ?? ?? ?? ?? ?? 03 00 3e 00"
        FORMAT="a 64-bit ELF shared object for x86-64"
        NM=(nm -D --defined-only); OBJDUMP=objdump ;;
    linux-aarch64)
        # e_machine EM_AARCH64
        EXPECTED_HEADER="7f 45 4c 46 02 01 ?? ?? ?? ?? ?? ?? ?? ?? ?? ?? 03 00 b7 00"
        FORMAT="a 64-bit ELF shared object for aarch64"
        NM=("$(binutils nm)" -D --defined-only); OBJDUMP=$(binutils objdump) ;;
    macos-aarch64)
        # magic MH_MAGIC_64, CPU type CPU_TYPE_ARM64, file type MH_DYLIB
        EXPECTED_HEADER="cf fa ed fe 0c 00 00 01 ?? ?? ?? ?? 06 00 00 00 ?? ?? ?? ??"
        FORMAT="a 64-bit Mach-O dynamic library for arm64"
        NM=(nm -gU) ;;
    *)
        echo "Unknown platform $PLATFORM. Known: linux-x86_64, linux-aarch64, macos-aarch64" >&2
        exit 1 ;;
esac

# the file format
HEADER=$(od -An -tx1 -N20 "$LIBRARY" | tr -s ' \n' ' ' | sed -e 's/^ //' -e 's/ $//')
# shellcheck disable=SC2053 # the expected header is a pattern
[[ "$HEADER" == $EXPECTED_HEADER ]] || fail "not $FORMAT (header: $HEADER)"
echo "ok: $FORMAT"

# the exports: the symbols of Mach-O have a leading underscore
NATIVES=$(grep -oE 'native [][A-Za-z0-9_<>]+ [A-Za-z0-9_]+\(' "$JAVA_SOURCE" \
    | sed -E 's/.* ([A-Za-z0-9_]+)\($/\1/' | LC_ALL=C sort)
[ -n "$NATIVES" ] || fail "no native methods found in $JAVA_SOURCE"
EXPORTS=$("${NM[@]}" "$LIBRARY" | awk '{ print $NF }' | sed 's/^_Java_/Java_/' \
    | { grep "^$PREFIX" || true; } | sed "s/^$PREFIX//" | LC_ALL=C sort)
if [ "$NATIVES" != "$EXPORTS" ]; then
    echo "$LIBRARY: the native methods of CocoJNI.java (<) and the exported JNI functions (>) differ:" >&2
    diff <(echo "$NATIVES") <(echo "$EXPORTS") >&2 || true
    exit 1
fi
echo "ok: exports the $(echo "$EXPORTS" | wc -l | tr -d ' ') native methods of CocoJNI.java"

# no fused multiply-add instructions
case "$PLATFORM" in
    *-aarch64)
        if [ "$PLATFORM" = macos-aarch64 ]; then
            DISASSEMBLY=$(otool -tv "$LIBRARY")
        else
            DISASSEMBLY=$("$OBJDUMP" -d "$LIBRARY")
        fi
        FUSED=$(grep -c -E '\s(fmadd|fmsub|fnmadd|fnmsub|fmla|fmls)\s' <<< "$DISASSEMBLY" || true)
        if [ "$FUSED" -ne 0 ]; then
            fail "$FUSED fused multiply-add instructions: build-native.sh must compile with -ffp-contract=off"
        fi
        echo "ok: no fused multiply-add instructions" ;;
esac

# the glibc that the library needs
case "$PLATFORM" in
    linux-*)
        GLIBC=$("$OBJDUMP" -T "$LIBRARY" | grep -oE 'GLIBC_[0-9]+(\.[0-9]+)*' | sed 's/^GLIBC_//' \
            | sort -t . -k 1,1n -k 2,2n -k 3,3n | tail -n 1)
        [ -n "$GLIBC" ] || fail "no glibc symbol versions found (objdump -T)"
        echo "ok: needs glibc $GLIBC or newer" ;;
esac
