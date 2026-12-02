#!/usr/bin/env bash

# Runs three COCO experiments of CMA-ES on the BBOB suite in dimensions 2, 3, 5 and 10 (BIPOP,
#   IPOP, IPOP with a diagonal covariance matrix), see README.md. COCO's data go to
#   exdata/<variant>. The whole run takes about 15 minutes. Further arguments go to all experiments,
#   e.g. "-Bcoco:suite-options=function_indices: 1-5".

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-WARN}

run() {
    local variant=$1
    local info=$2
    shift 2

    "${SHELL:-bash}" "$EVOAL_HOME/bin/evoal-coco-experiment.sh" . \
        "$variant-d2.ol,$variant-d3.ol,$variant-d5.ol,$variant-d10.ol" output \
        "-Bcoco:result-folder=$variant" "-Bcoco:algorithm-name=$variant" "-Bcoco:algorithm-info=$info" \
        "$@"
}

run cma-es-bipop "EvoAl CMA-ES, full covariance matrix, BIPOP restarts, sigma0 2, budget 1e4 D" "$@"
run cma-es-ipop "EvoAl CMA-ES, full covariance matrix, IPOP restarts, sigma0 2, budget 1e4 D" "$@"
run sep-cma-es-ipop "EvoAl CMA-ES, diagonal covariance matrix, IPOP restarts, sigma0 2, budget 1e4 D" "$@"
