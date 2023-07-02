#!/bin/bash

mkdir -p evoal/plugins
mkdir -p evoal/bin
mkdir -p evoal/definitions

EVOAL_HOME=evoal/
PROJECT_HOME=src/
RELEASE_PLUGINS=benchmark.coco

cp -r $PROJECT_HOME/de.evoal.$RELEASE_PLUGINS/target/coco.evoal evoal/plugins/coco.evoal


# link scripts
for NAME in $RELEASE_PLUGINS; do
    echo "Copying scripts of plugin $NAME"

    if [ -e "$PROJECT_HOME/de.evoal.$NAME/scripts" ]; then
      for SCRIPT in $PROJECT_HOME/de.evoal.$NAME/scripts/*; do
        cp $SCRIPT "$EVOAL_HOME/bin/`basename $SCRIPT`"
      done
    fi
done

# copy definitions
for NAME in $RELEASE_PLUGINS; do
    echo "Copying definitions of plugin $NAME"

    PLUGIN_BASE="$PROJECT_HOME/de.evoal.$NAME/src/main/resources"
    if [ -e $PLUGIN_BASE ]; then
      DEFINITION_FILES=`cd $PLUGIN_BASE && find . -name "*dl"`

      for DF in $DEFINITION_FILES; do
        mkdir -p $EVOAL_HOME/definitions/`dirname "$DF"`
        cp $PLUGIN_BASE/$DF "$EVOAL_HOME/definitions/$DF"
      done
    fi
done