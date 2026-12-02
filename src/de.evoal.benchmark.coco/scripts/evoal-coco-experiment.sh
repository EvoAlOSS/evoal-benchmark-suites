#!/usr/bin/env bash
#
# Runs a COCO experiment: every algorithm configuration (one per dimension) for every problem of
#   the COCO suite in its dimension. COCO writes its data for cocopp to exdata/<result folder> in the
#   execution folder (-Bcoco:result-folder=..., default evoal). EvoAl's statistics go to the output
#   folder. Further -B arguments, e.g. -Bcoco:suite-options="function_indices: 1-5", follow the
#   output folder. EVOAL_SEED, EVOAL_LOGGING, EVOAL_VM and EVOAL_DEBUG work as for evoal-search.sh.
#

if [ -z ${EVOAL_HOME+x} ]; then
  EVOAL_HOME=$( cd -- "$(dirname $0)/../" >/dev/null 2>&1 ; pwd -P )
fi

source $EVOAL_HOME/bin/paths.env

if [ "$#" -lt 3 ]; then
    echo "Usage: $0 <execution-folder> <OL files, separated by commas> <output-folder> [-B...]"
    exit 1
fi

cd "$1" || exit 1

POSITIONAL_ARGUMENTS=( "$@" )
ADDITIONAL_ARGUMENTS=("${POSITIONAL_ARGUMENTS[@]:3}")

declare -a LOCAL_JVM_ARGUMENTS=()

if [ ${EVOAL_VM+x} ]; then
  LOCAL_JVM_ARGUMENTS+=( "${EVOAL_VM[@]}" )
fi

if [ ${EVOAL_DEBUG+x} ]; then
  LOCAL_JVM_ARGUMENTS+=( "-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=1044" )
fi

if [ ${EVOAL_LOGGING+x} ]; then
  ADDITIONAL_ARGUMENTS+=( "-Bcore:logging=$EVOAL_LOGGING" )
fi

if [ ${EVOAL_SEED+x} ]; then
  ADDITIONAL_ARGUMENTS+=( "-Bcore:seed=$EVOAL_SEED" )
fi

set -x -e -u
java ${LOCAL_JVM_ARGUMENTS[@]+"${LOCAL_JVM_ARGUMENTS[@]}"} \
     ${EVOAL_JVM_ARGUMENTS[@]} \
     "-Bcore:main=coco-experiment" \
     "-Boptimisation:evaluation-output-folder=$3" \
     "-Bcoco:configurations=$2" \
     ${ADDITIONAL_ARGUMENTS[@]+"${ADDITIONAL_ARGUMENTS[@]}"}

exit $?
