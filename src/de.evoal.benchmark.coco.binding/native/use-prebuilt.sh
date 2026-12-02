#!/bin/bash
#
# Puts the committed macOS arm64 library (native/prebuilt/macos-aarch64) where CocoJNI loads it from if
#   no library was built for macOS, e.g. because the CI job binding:native-macos failed. The committed
#   library is used only if it was built from the current sources (SOURCES.sha256, see
#   update-prebuilt.sh). Otherwise the script fails, so the jar never contains a library of other
#   sources. A library built by the CI is kept.
#
# Needs bash and sha256sum or shasum.
#
# Usage: use-prebuilt.sh
#
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
MODULE="$HERE/.."
PLATFORM=macos-aarch64
TARGET="$MODULE/src/main/resources/de/evoal/benchmark/coco/binding/lib/$PLATFORM"
PREBUILT="$HERE/prebuilt/$PLATFORM"

if [ -f "$TARGET/libCocoJNI.dylib" ]; then
    echo "Using the macOS library built by the CI"
    exit 0
fi

EXPECTED=$(cat "$PREBUILT/SOURCES.sha256")
ACTUAL=$(bash "$HERE/sources-sha256.sh")
if [ "$EXPECTED" != "$ACTUAL" ]; then
    echo "The committed macOS library is outdated: it was built from the sources $EXPECTED, the current" >&2
    echo "  sources are $ACTUAL. Run native/update-prebuilt.sh on a Mac and commit the result." >&2
    exit 1
fi

mkdir -p "$TARGET"
cp "$PREBUILT/libCocoJNI.dylib" "$TARGET/libCocoJNI.dylib"
echo "Using the committed macOS library (sources $ACTUAL)"
