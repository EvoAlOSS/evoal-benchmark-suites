#!/bin/bash

mkdir -p evoal/plugins
mkdir -p evoal/bin
mkdir -p evoal/definitions

cp -r src/de.evoal.benchmark.coco/target/coco.evoal evoal/plugins/coco.evoal
cp -r src/de.evoal.benchmark.coco/scripts/* evoal/bin
cp -r src/de.evoal.benchmark.coco/src/main/resources/*dl evoal/definitions