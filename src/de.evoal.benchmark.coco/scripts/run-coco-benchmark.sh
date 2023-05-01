#!/bin/bash

source $( cd -- "$(dirname $0)/" >/dev/null 2>&1 ; pwd -P)/paths.env

if [ "$#" -ne 4 ]; then
    echo "Usage: $0 <execution-folder> <budget-multiplier> <suites> <runs-per-problem>"
    exit 1
fi

cd $1

set -x
java -Djava.library.path=. \
     $CLASSPATH \
     "-Bcore:logging=INFO" \
     "-Bcore:main=coco-benchmark" \
     "-Bcoco:budget-multiplier=$2" \
     "-Bcoco:suites=$3" \
     "-Bcoco:runs-per-problem=$4"
