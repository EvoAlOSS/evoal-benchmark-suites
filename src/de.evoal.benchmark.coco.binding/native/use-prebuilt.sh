#!/bin/bash
#
# Puts the committed macOS arm64 library (native/prebuilt/macos-aarch64) where CocoJNI loads it from if
#   no library was built for macOS, e.g. because the CI job binding:native-macos failed. The committed
#   library is used only if it was built from the current sources (SOURCES.sha256, see
#   update-prebuilt.sh). Otherwise the script fails, so the jar never contains a library of other
#   sources. A library built by the CI is kept.
#
# The committed library itself is checked first, also when the CI built a library, as no pipeline
#   loads it (the Mac runners fail): it must not be a Git LFS pointer (a clone without Git LFS), must be
#   a 64-bit Mach-O dynamic library for arm64 (its header, read with od, so no Mac is needed), and must
#   have the SHA-256 that update-prebuilt.sh wrote (LIBRARY.sha256).
#
# Needs bash, od and sha256sum or shasum.
#
# Usage: use-prebuilt.sh
#          COCO_PREBUILT_FOLDER=<folder> use-prebuilt.sh checks the library of another folder (tests)
#
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
MODULE="$HERE/.."
PLATFORM=macos-aarch64
TARGET="$MODULE/src/main/resources/de/evoal/benchmark/coco/binding/lib/$PLATFORM"
PREBUILT="${COCO_PREBUILT_FOLDER:-$HERE/prebuilt/$PLATFORM}"
LIBRARY="$PREBUILT/libCocoJNI.dylib"

fail() {
    echo "$1" >&2
    exit 1
}

sha256() {
    if command -v sha256sum > /dev/null; then
        sha256sum "$1" | cut -d ' ' -f 1
    else
        shasum -a 256 "$1" | cut -d ' ' -f 1
    fi
}

# the committed library
[ -f "$LIBRARY" ] || fail "The committed macOS library $LIBRARY is missing."
if head -c 100 "$LIBRARY" | grep -q '^version https://git-lfs'; then
    fail "The committed macOS library $LIBRARY is a Git LFS pointer, not the library: run git lfs pull."
fi
# magic (MH_MAGIC_64), CPU type (CPU_TYPE_ARM64), file type (MH_DYLIB) of the Mach-O header, little endian
HEADER=$(od -An -tx1 -N16 "$LIBRARY" | tr -s ' \n' ' ' | sed -e 's/^ //' -e 's/ $//')
case "$HEADER" in
    "cf fa ed fe 0c 00 00 01 "??" "??" "??" "??" 06 00 00 00") ;;
    *) fail "The committed macOS library $LIBRARY is not a 64-bit Mach-O dynamic library for arm64 (header: $HEADER)." ;;
esac
EXPECTED_LIBRARY=$(cat "$PREBUILT/LIBRARY.sha256")
ACTUAL_LIBRARY=$(sha256 "$LIBRARY")
if [ "$EXPECTED_LIBRARY" != "$ACTUAL_LIBRARY" ]; then
    fail "The committed macOS library $LIBRARY was changed: its SHA-256 is $ACTUAL_LIBRARY, update-prebuilt.sh wrote
  $EXPECTED_LIBRARY. Run native/update-prebuilt.sh on a Mac and commit the result."
fi

if [ -f "$TARGET/libCocoJNI.dylib" ]; then
    echo "Using the macOS library built by the CI (the committed library is intact)"
    exit 0
fi

EXPECTED=$(cat "$PREBUILT/SOURCES.sha256")
ACTUAL=$(bash "$HERE/sources-sha256.sh")
if [ "$EXPECTED" != "$ACTUAL" ]; then
    fail "The committed macOS library is outdated: it was built from the sources $EXPECTED, the current
  sources are $ACTUAL. Run native/update-prebuilt.sh on a Mac and commit the result."
fi

mkdir -p "$TARGET"
cp "$LIBRARY" "$TARGET/libCocoJNI.dylib"
echo "Using the committed macOS library (sources $ACTUAL)"
