#!/bin/bash
#
# Replaces the C sources of the binding with those of a COCO release: the amalgamation of COCO's
#   C code (coco.c, coco.h) as COCO's own build creates it for its Java example (do.py
#   build-java, release mode: without #line directives), but without COCO's runtime
#   (coco_runtime_c.c), which the binding replaces with evoal_coco_runtime.c, and COCO's JNI code
#   (CocoJNI.c) with the function names of the binding's package. COCO's VERSION and REVISION files
#   record the release. The binding's own files (evoal_*) stay as they are. Afterwards,
#   build-native.sh builds the native library.
#
# Needs bash, git and python3.
#
# Usage: update-coco.sh <COCO release tag, e.g. v2.6.3>
#
set -euo pipefail

if [ $# -ne 1 ]; then
    echo "Usage: $0 <COCO release tag>" >&2
    exit 1
fi

TAG=$1
HERE=$(cd "$(dirname "$0")" && pwd)
TARGET="$HERE/../src/main/c"

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

git clone --quiet --branch "$TAG" --depth 1 https://github.com/numbbo/coco.git "$WORK/coco"

cd "$WORK/coco"
python3 -I - <<'EOF'
import os
import sys

sys.path.insert(0, os.getcwd())
import do

version = do.git_version(pep440=True)
# COCO's Java build adds code-experiments/src/coco_runtime_c.c, the binding has its own runtime
do.amalgamate(do.CORE_FILES, 'code-experiments/build/java/coco.c', True, {"COCO_VERSION": version})
do.expand_file('code-experiments/src/coco.h', 'code-experiments/build/java/coco.h', {'COCO_VERSION': version})
do.write_file(do.git_revision(), 'code-experiments/build/java/REVISION')
do.write_file(do.git_version(), 'code-experiments/build/java/VERSION')
EOF

JAVA_BUILD="$WORK/coco/code-experiments/build/java"
PREFIX=de_evoal_benchmark_coco_binding_CocoJNI

cp "$JAVA_BUILD/coco.c" "$JAVA_BUILD/coco.h" "$JAVA_BUILD/VERSION" "$JAVA_BUILD/REVISION" "$TARGET/"
sed -e "s/Java_CocoJNI_/Java_${PREFIX}_/g" \
    -e "s/#include \"CocoJNI.h\"/#include \"${PREFIX}.h\"/" \
    "$JAVA_BUILD/CocoJNI.c" > "$TARGET/${PREFIX}.c"

echo "Updated the C sources to COCO $(cat "$TARGET/VERSION") ($(cat "$TARGET/REVISION"))"
