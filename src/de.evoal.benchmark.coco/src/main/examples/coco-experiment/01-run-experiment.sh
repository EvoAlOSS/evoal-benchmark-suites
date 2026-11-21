#!/usr/bin/env bash

# Runs two COCO experiments on the BBOB suite in dimensions 2, 3 and 5, random search and an
#   evolutionary algorithm, see README.md. COCO's data go to exdata/random-search and exdata/ea.

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-WARN}

"${SHELL:-bash}" "$EVOAL_HOME/bin/evoal-coco-experiment.sh" . \
    random-search-d2.ol,random-search-d3.ol,random-search-d5.ol output \
    -Bcoco:result-folder=random-search -Bcoco:algorithm-name=random-search \
    "-Bcoco:algorithm-info=random search, 10 samples per iteration" \
    "$@"

"${SHELL:-bash}" "$EVOAL_HOME/bin/evoal-coco-experiment.sh" . \
    ea-d2.ol,ea-d3.ol,ea-d5.ol output \
    -Bcoco:result-folder=ea -Bcoco:algorithm-name=ea \
    "-Bcoco:algorithm-info=(20 + 20) evolutionary algorithm, SBX crossover, polynomial mutation" \
    "$@"
