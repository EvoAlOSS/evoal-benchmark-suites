#!/bin/bash
#
# Computes the reference values of the plugin's tests with the official C++ code of the CEC 2013
#   LSGO benchmark: unpacks the C++ sources of lsgo_2013_benchmarks.zip, gives them the data that
#   conversion/convert-lsgo-data.py converts from the MATLAB files (the C++ text files of the
#   package round the values to 16 digits, so the C++ code would compute with slightly different
#   data than the plugin), builds reference-values.cpp with them and writes its output.
#
# Needs bash, unzip, python3 and a C++ compiler (c++). The compiler must not fuse multiplications
#   and additions (-ffp-contract=off), as Java does not either.
#
# Usage: create-reference-values.sh <lsgo_2013_benchmarks.zip> <output CSV>
#
set -euo pipefail

if [ $# -ne 2 ]; then
    echo "Usage: $0 <lsgo_2013_benchmarks.zip> <output CSV>" >&2
    exit 1
fi

ARCHIVE=$(cd "$(dirname "$1")" && pwd)/$(basename "$1")
OUTPUT=$(cd "$(dirname "$2")" && pwd)/$(basename "$2")
HERE=$(cd "$(dirname "$0")" && pwd)

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

python3 -I "$HERE/../conversion/convert-lsgo-data.py" "$ARCHIVE" "$WORK/data" > /dev/null
unzip -q "$ARCHIVE" 'lsgo_2013_benchmarks/cpp/*' -x 'lsgo_2013_benchmarks/cpp/cdatafiles/*' -d "$WORK"

# the converted data under the names the C++ code reads
mkdir -p "$WORK/run/cdatafiles" "$WORK/run/bounds"
for FUNCTION in $(seq 1 15); do
    FOLDER="$WORK/data/$(printf 'f%02d' "$FUNCTION")"
    for VARIABLE in xopt p s w R25 R50 R100; do
        if [ -e "$FOLDER/$VARIABLE.txt" ]; then
            cp "$FOLDER/$VARIABLE.txt" "$WORK/run/cdatafiles/F$FUNCTION-$VARIABLE.txt"
        fi
    done
    cp "$FOLDER/lb.txt" "$WORK/run/bounds/F$FUNCTION-lb.txt"
    cp "$FOLDER/ub.txt" "$WORK/run/bounds/F$FUNCTION-ub.txt"
done

SOURCES="$WORK/lsgo_2013_benchmarks/cpp"
c++ -std=c++11 -O2 -ffp-contract=off -I "$SOURCES" -o "$WORK/reference-values" \
    "$HERE/reference-values.cpp" "$SOURCES/Benchmarks.cpp" "$SOURCES"/F[0-9]*.cpp

(cd "$WORK/run" && "$WORK/reference-values") > "$OUTPUT"
echo "Wrote $(($(wc -l < "$OUTPUT") - 1)) reference values to $OUTPUT"
