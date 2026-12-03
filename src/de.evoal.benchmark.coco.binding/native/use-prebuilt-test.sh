#!/bin/bash
#
# Tests the checks of the committed macOS library in use-prebuilt.sh: the script must fail for a Git LFS
#   pointer, for a library that is not a Mach-O library for arm64 (an ELF file) and for a library with
#   a changed byte. Each case is a copy of the committed folder in a temporary folder
#   (COCO_PREBUILT_FOLDER), so the module is not touched. The intact library is tested by every
#   pipeline, which runs use-prebuilt.sh itself.
#
# Needs what use-prebuilt.sh needs, and the committed library (Git LFS).
#
# Usage: use-prebuilt-test.sh
#
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
PREBUILT="$HERE/prebuilt/macos-aarch64"
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

FAILURES=0

# expect_failure <case> <part of the message>: use-prebuilt.sh fails with the message for the folder
#   $WORK/<case>
expect_failure() {
    local output
    if output=$(COCO_PREBUILT_FOLDER="$WORK/$1" bash "$HERE/use-prebuilt.sh" 2>&1); then
        echo "FAILED $1: use-prebuilt.sh accepted the library" >&2
        FAILURES=$((FAILURES + 1))
    elif ! grep -q "$2" <<< "$output"; then
        echo "FAILED $1: unexpected message: $output" >&2
        FAILURES=$((FAILURES + 1))
    else
        echo "ok $1"
    fi
}

# copy <case>: a copy of the committed folder
copy() {
    mkdir -p "$WORK/$1"
    cp "$PREBUILT"/* "$WORK/$1/"
}

copy lfs-pointer
printf 'version https://git-lfs.github.com/spec/v1\noid sha256:%s\nsize 1\n' "$(cat "$PREBUILT/LIBRARY.sha256")" \
    > "$WORK/lfs-pointer/libCocoJNI.dylib"
expect_failure lfs-pointer "Git LFS pointer"

copy elf
printf '\177ELF\002\001\001\000\000\000\000\000\000\000\000\000\003\000\076\000' > "$WORK/elf/libCocoJNI.dylib"
expect_failure elf "not a 64-bit Mach-O dynamic library for arm64"

copy changed-byte
# the last byte, so the header stays valid
SIZE=$(wc -c < "$WORK/changed-byte/libCocoJNI.dylib" | tr -d ' ')
LAST=$(od -An -tu1 -j $((SIZE - 1)) -N1 "$WORK/changed-byte/libCocoJNI.dylib" | tr -d ' ')
printf '%b' "\\$(printf '%03o' $(((LAST + 1) % 256)))" \
    | dd of="$WORK/changed-byte/libCocoJNI.dylib" bs=1 seek=$((SIZE - 1)) conv=notrunc 2> /dev/null
expect_failure changed-byte "was changed"

if [ "$FAILURES" -gt 0 ]; then
    echo "$FAILURES checks of use-prebuilt.sh failed" >&2
    exit 1
fi
echo "All checks of use-prebuilt.sh work"
