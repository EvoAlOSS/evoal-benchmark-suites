#!/usr/bin/env bash

# Compares every CMA-ES variant of 01-run-experiments.sh with the archived entry of the same
#   variant with COCO's post-processing (cocopp, Python: pip install cocopp), then all of them
#   together; the figures and tables go to ppdata/, see README.md. cocopp downloads the
#   archived data on first use.

set -e

if ! python3 -c "import cocopp" 2>/dev/null; then
    echo "cocopp is not installed: pip install cocopp" >&2
    exit 1
fi

python3 -m cocopp -o ppdata/cma-es-bipop exdata/cma-es-bipop bbob/2009/BIPOP-CMA-ES_hansen
python3 -m cocopp -o ppdata/cma-es-ipop exdata/cma-es-ipop bbob/2010/IPOP-CMA-ES_ros
python3 -m cocopp -o ppdata/sep-cma-es-ipop exdata/sep-cma-es-ipop bbob/2009/IPOP-SEP-CMA-ES_ros
python3 -m cocopp -o ppdata/all exdata/cma-es-bipop exdata/cma-es-ipop exdata/sep-cma-es-ipop \
    bbob/2009/BIPOP-CMA-ES_hansen bbob/2010/IPOP-CMA-ES_ros bbob/2009/IPOP-SEP-CMA-ES_ros
