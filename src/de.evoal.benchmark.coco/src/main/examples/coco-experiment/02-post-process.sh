#!/usr/bin/env bash

# Compares the two experiments of 01-run-experiment.sh with COCO's post-processing (cocopp, Python:
#   pip install cocopp); the figures and tables go to ppdata/, see README.md.

set -e

if ! python3 -c "import cocopp" 2>/dev/null; then
    echo "cocopp is not installed: pip install cocopp" >&2
    exit 1
fi

python3 -m cocopp -o ppdata exdata/random-search exdata/ea
