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
# The package is evoal-core's Linux x86_64 package of the version EVOAL_PACKAGE_VERSION (the tag of a
#   release), otherwise its nightly package (the branch release of evoal-core). ci/evoal-package.sh
#   chooses and downloads it, as for ci/download-evoal-lang.sh.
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

# shellcheck source=ci/evoal-package.sh
source "$(dirname "$0")/evoal-package.sh"
PACKAGE_URL=$(evoal_package_url linux-x86_64)

WORK=$(mktemp -d)
cd "$WORK"

echo "Downloading $PACKAGE_URL"
evoal_download "$PACKAGE_URL" evoal.zip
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
    while IFS= read -r SCRIPT; do
        echo "  $SCRIPT" >&2
    done <<< "$NOT_EXECUTABLE"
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
