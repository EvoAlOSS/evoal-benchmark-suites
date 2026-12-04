#!/bin/bash
#
# Installs the plugins of this repository from the archive of a release (ci/create-archive.sh) into
#   EvoAl's Linux package and runs an example of each plugin from the installation, as a user would:
#   unzip the archive, copy its folder evoal/ into the installation, update the credits of the
#   installation, check that every script in bin/ and examples/ is executable for everyone, and run
#   the LSGO example lsgo-linkage-crossover and the COCO experiment of coco-experiment on one function
#   by their paths, so that the examples start EvoAl's launchers by their shebang. evoal-core's job
#   evoal:package-smoke-test does the same for EvoAl.
#
# The package is evoal-core's package of the version EVOAL_PACKAGE_VERSION (the tag of a release),
#   otherwise its nightly package (the branch release of evoal-core).
#
# Needs bash, curl, unzip, Java 25 and libopenblas0 (EvoAl's statistics).
#
# Usage: ci/smoke-test.sh <archive of ci/create-archive.sh>
#
set -euo pipefail

ARCHIVE=$(cd "$(dirname "${1:?Usage: $0 <archive>}")" && pwd)/$(basename "$1")
if [ ! -f "$ARCHIVE" ]; then
    echo "The archive $ARCHIVE does not exist" >&2
    exit 1
fi
CORE_PACKAGES="${CI_API_V4_URL:-https://gitlab.informatik.uni-bremen.de/api/v4}/projects/30380/packages/generic"

if [ -n "${EVOAL_PACKAGE_VERSION:-}" ]; then
    PACKAGE_URL="$CORE_PACKAGES/evoal-release/$EVOAL_PACKAGE_VERSION/evoal-$EVOAL_PACKAGE_VERSION-linux-x86_64.zip"
else
    PACKAGE_URL="$CORE_PACKAGES/evoal-nightly/nightly/evoal-nightly-linux-x86_64.zip"
fi

WORK=$(mktemp -d)
cd "$WORK"

echo "Downloading $PACKAGE_URL"
# the job token in CI, as evoal-core's own smoke test does (the package registry may not be public)
AUTHENTICATION=()
if [ -n "${CI_JOB_TOKEN:-}" ]; then
    AUTHENTICATION=(--header "JOB-TOKEN: $CI_JOB_TOKEN")
fi
curl --fail --silent --show-error --location "${AUTHENTICATION[@]}" --output evoal.zip "$PACKAGE_URL"
unzip -q evoal.zip
EVOAL_HOME=$(find "$WORK" -mindepth 1 -maxdepth 1 -type d -name 'evoal-*' | head -1)
export EVOAL_HOME

echo "Installing the plugins of $ARCHIVE into $EVOAL_HOME"
mkdir plugins
(cd plugins && unzip -q "$ARCHIVE")
cp -r plugins/evoal/* "$EVOAL_HOME"/
bash "$EVOAL_HOME/bin/evoal-credits.sh" release-files "$EVOAL_HOME"

# every script is executable for everyone (the job runs as root, for which test -x would pass with any
#   execute bit)
NOT_EXECUTABLE=$(find "$EVOAL_HOME/bin" "$EVOAL_HOME/examples" -name '*.sh' ! -perm -a+x)
if [ -n "$NOT_EXECUTABLE" ]; then
    echo "Scripts that are not executable for everyone:" >&2
    echo "$NOT_EXECUTABLE" | sed 's/^/  /' >&2
    exit 1
fi

export EVOAL_LOGGING=WARN

echo "Running the LSGO example lsgo-linkage-crossover"
cd "$EVOAL_HOME/examples/lsgo-linkage-crossover"
./01-run-search.sh
test -n "$(find output -type f)"

echo "Running the COCO experiment of coco-experiment on f1"
cd "$EVOAL_HOME/examples/coco-experiment"
./01-run-experiment.sh "-Bcoco:suite-options=function_indices: 1"
test -n "$(find exdata -name '*.info')"

echo "The plugins run in EvoAl's package"
