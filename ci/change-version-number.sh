#!/bin/bash
#
# Sets the EvoAl version that the plugins are built against and the path of EvoAl's package
#   registry:
#   - the version in .mvn/maven.config (-Drevision), the version of the aggregator and the plugins,
#   - the version of the parent de.evoal:core.plugin of the plugins (Maven does not interpolate
#     ${revision} in the version of a parent outside the build),
#   - the path of EvoAl's registry in the poms (packages/maven/<path>/). Maven 3.9 does not
#     interpolate properties in the repositories that resolve a parent outside the build.
#
# The tag pipeline runs it with the tag's version (registry path of the tag, where evoal-core's tag
#   pipeline deploys its release), as evoal-core's ci/change-version-number.sh does for its manifests.
#   The pipelines of release run it with --registry release (the version stays). To build the sources
#   of a tag, run it with the tag's version, then build as usual. For a new snapshot of develop, run
#   it with the snapshot version (registry path develop).
#
# Usage: ci/change-version-number.sh [<version> [<registry path>]]
#          (default: $CI_COMMIT_TAG, the registry path develop for a -SNAPSHOT version, otherwise the
#          version)
#        ci/change-version-number.sh --registry <registry path>   (the version of .mvn/maven.config)
#
set -euo pipefail

CONFIG=.mvn/maven.config
POMS="src/pom.xml src/de.evoal.benchmark.coco/pom.xml src/de.evoal.benchmark.lsgo/pom.xml"

if [ "${1:-}" = "--registry" ]; then
    VERSION=$(sed -n 's/^-Drevision=//p' "$CONFIG")
    REGISTRY=${2:?Usage: $0 --registry <registry path>}
else
    VERSION=${1:-${CI_COMMIT_TAG:-}}
    if [ -z "$VERSION" ]; then
        echo "Usage: $0 [<version> [<registry path>]] (or set CI_COMMIT_TAG)" >&2
        exit 1
    fi
    case "$VERSION" in
        *-SNAPSHOT) REGISTRY=${2:-develop} ;;
        *) REGISTRY=${2:-$VERSION} ;;
    esac
fi

echo "Changing the EvoAl version of the plugins to $VERSION, the registry path to $REGISTRY"

printf -- '-Drevision=%s\n' "$VERSION" > "$CONFIG"

for FILE in src/de.evoal.benchmark.coco/pom.xml src/de.evoal.benchmark.lsgo/pom.xml; do
    # the line after <artifactId>core.plugin</artifactId> holds the parent's version
    sed -e "/<artifactId>core\.plugin<\/artifactId>/{n;s#<version>[^<]*</version>#<version>${VERSION}</version>#;}" \
        "$FILE" > "$FILE.tmp"
    mv "$FILE.tmp" "$FILE"
    if ! grep -A1 '<artifactId>core\.plugin</artifactId>' "$FILE" | grep -q "<version>${VERSION}</version>"; then
        echo "$FILE: the version of the parent core.plugin was not changed" >&2
        exit 1
    fi
done

for FILE in $POMS; do
    # only the registry of evoal-core (project 30380)
    sed -e "s#/projects/30380/packages/maven/[^/<]*/</url>#/projects/30380/packages/maven/${REGISTRY}/</url>#" \
        "$FILE" > "$FILE.tmp"
    mv "$FILE.tmp" "$FILE"
    if ! grep -q "/projects/30380/packages/maven/${REGISTRY}/</url>" "$FILE"; then
        echo "$FILE: the registry path was not changed" >&2
        exit 1
    fi
done
