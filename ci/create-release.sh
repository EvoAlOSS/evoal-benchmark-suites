#!/bin/bash
#
# Assembles the plugins of this repository in the layout of an EvoAl release: evoal/plugins/<artifact>,
#   evoal/bin (the scripts of a plugin), evoal/definitions (its DL files) and evoal/examples (its
#   examples, src/main/examples, without the references in expected/). The JVM options of a plugin
#   (src/main/options) go into its plugin folder. evoal/licenses holds EvoAl's licence texts
#   (src/target/evoal-licenses, unpacked from core.main by mvn package), among them those of the
#   plugins' third-party code. Copy the folders into an EvoAl installation to use the plugins, then
#   run bin/evoal-credits.sh release-files "$EVOAL_HOME" to update its NOTICE, licenses/ and sbom.json.
#
set -e

EVOAL_HOME=evoal
PROJECT_HOME=src

# module folder (src/de.evoal.<name>) and artifact of every plugin of a release
RELEASE_PLUGINS="benchmark.lsgo:benchmark.lsgo benchmark.coco:benchmark.coco"

# an earlier release would nest the copied plugin folders
rm -rf "$EVOAL_HOME"
mkdir -p "$EVOAL_HOME/plugins" "$EVOAL_HOME/bin" "$EVOAL_HOME/definitions" "$EVOAL_HOME/examples"

for ENTRY in $RELEASE_PLUGINS; do
    NAME=${ENTRY%%:*}
    ARTIFACT=${ENTRY#*:}
    MODULE="$PROJECT_HOME/de.evoal.$NAME"

    echo "Copying plugin $NAME ($ARTIFACT)"
    cp -r "$MODULE/target/$ARTIFACT" "$EVOAL_HOME/plugins/$ARTIFACT"

    # JVM options of the plugin (JVM_OPTS), which the start scripts of EvoAl read
    if [ -d "$MODULE/src/main/options" ]; then
        cp "$MODULE"/src/main/options/* "$EVOAL_HOME/plugins/$ARTIFACT/"
    fi

    if [ -d "$MODULE/scripts" ]; then
        cp "$MODULE"/scripts/* "$EVOAL_HOME/bin/"
    fi

    RESOURCES="$MODULE/src/main/resources"
    if [ -d "$RESOURCES" ]; then
        (cd "$RESOURCES" && find . -name "*.dl") | while read -r DEFINITION; do
            mkdir -p "$EVOAL_HOME/definitions/$(dirname "$DEFINITION")"
            cp "$RESOURCES/$DEFINITION" "$EVOAL_HOME/definitions/$DEFINITION"
        done
    fi

    if [ -d "$MODULE/src/main/examples" ]; then
        cp -r "$MODULE"/src/main/examples/* "$EVOAL_HOME/examples/"
    fi
done

# the references of the examples (the integration tests compare with them) are not part of the release
rm -rf "$EVOAL_HOME"/examples/*/expected

# EvoAl's licence texts (an existing text of the installation is the same)
echo "Copying EvoAl's licence texts"
mkdir -p "$EVOAL_HOME/licenses"
cp "$PROJECT_HOME"/target/evoal-licenses/META-INF/evoal/licenses/*.txt "$EVOAL_HOME/licenses/"
