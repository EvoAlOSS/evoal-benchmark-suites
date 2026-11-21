#!/bin/bash
#
# Prints the SHA-256 of the sources of the native library: the C files, headers, VERSION and REVISION
#   in src/main/c, CocoJNI.java (for
#   the JNI header) and build-native.sh, each with its path relative to the module. update-prebuilt.sh
#   stores it with the committed library, use-prebuilt.sh compares it with the current sources.
#
# Needs bash and sha256sum (Linux) or shasum (macOS).
#
# Usage: sources-sha256.sh
#
set -euo pipefail

MODULE="$(cd "$(dirname "$0")/.." && pwd)"

if command -v sha256sum > /dev/null; then
    HASH=(sha256sum)
else
    HASH=(shasum -a 256)
fi

cd "$MODULE"
{
    find src/main/c -type f \( -name '*.c' -o -name '*.h' -o -name VERSION -o -name REVISION \)
    echo src/main/java/de/evoal/benchmark/coco/binding/CocoJNI.java
    echo native/build-native.sh
} | LC_ALL=C sort | while read -r FILE; do
    "${HASH[@]}" "$FILE"
done | "${HASH[@]}" | cut -d ' ' -f 1
