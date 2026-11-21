#!/bin/bash
#
# Builds the macOS arm64 library with build-native.sh and stores it as the committed fallback in
#   native/prebuilt/macos-aarch64 (libCocoJNI.dylib, Git LFS) with the SHA-256 of its sources
#   (SOURCES.sha256). The CI uses it if its job binding:native-macos fails (see use-prebuilt.sh). Run it
#   on a Mac after every change of the sources (src/main/c, CocoJNI.java, build-native.sh) and commit
#   both files.
#
# Needs what build-native.sh needs, on macOS arm64.
#
# Usage: update-prebuilt.sh
#
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
MODULE="$HERE/.."
PLATFORM=macos-aarch64
LIBRARY="$MODULE/src/main/resources/de/evoal/benchmark/coco/binding/lib/$PLATFORM/libCocoJNI.dylib"
PREBUILT="$HERE/prebuilt/$PLATFORM"

if [ "$(uname -s)-$(uname -m)" != "Darwin-arm64" ]; then
    echo "The committed library is built on macOS arm64, not on $(uname -s)-$(uname -m)" >&2
    exit 1
fi

bash "$HERE/build-native.sh"

mkdir -p "$PREBUILT"
cp "$LIBRARY" "$PREBUILT/libCocoJNI.dylib"
bash "$HERE/sources-sha256.sh" > "$PREBUILT/SOURCES.sha256"

echo "Updated $PREBUILT (sources $(cat "$PREBUILT/SOURCES.sha256"))"
