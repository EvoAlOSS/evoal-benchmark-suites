#!/bin/bash
#
# Compares the commit of evoal-core that the snapshot of the build comes from with the commit that the
#   evoal-lang of ci/download-evoal-lang.sh comes from, and says in the log when they differ.
#   benchmarks:verify runs it after Maven, also when Maven fails.
#
# On the develop path, ci/download-evoal-lang.sh takes evoal-lang from evoal-core's zip
#   evoal-develop/develop/evoal-lang.zip, which evoal-core uploads right after the deploy of the
#   snapshot, and keeps the commit of the zip (commit=) in evoal-develop.txt of the folder. A push to
#   evoal-core's develop between the download and Maven's resolution of the snapshot, or between the
#   deploy and the upload of evoal-core, mixes two commits, and the integration tests can then fail
#   although the suites are fine. The commit of the snapshot is git.commit.id in
#   META-INF/evoal/build.properties of the core.main jar of the local Maven repository (the folder of
#   -Dmaven.repo.local in MAVEN_OPTS, otherwise ~/.m2/repository), of the version that
#   .mvn/maven.config sets (-Drevision).
#
# The script only informs: it ends with exit code 0 in every case, also when it cannot compare (no
#   evoal-develop.txt outside the develop path, no jar when Maven failed before it resolved EvoAl).
#
# Needs bash and unzip.
#
# Usage: ci/compare-evoal-lang-commit.sh <folder of ci/download-evoal-lang.sh>
#
set -uo pipefail

if [ $# -ne 1 ] || [ -z "$1" ]; then
    echo "Usage: $0 <folder of ci/download-evoal-lang.sh>" >&2
    exit 0
fi
STATE="$1/evoal-develop.txt"
if [ ! -f "$STATE" ]; then
    echo "$STATE does not exist (only the develop path of ci/download-evoal-lang.sh writes it), so there is no commit of evoal-lang to compare with the snapshot of evoal-core"
    exit 0
fi
LANG_COMMIT=$(sed -n 's/^commit=//p' "$STATE" | tr -d '\r' | head -1)
if [ -z "$LANG_COMMIT" ]; then
    echo "$STATE names no commit of evoal-core, so there is nothing to compare with the snapshot"
    exit 0
fi

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
VERSION=$(grep -o -e '-Drevision=[^ ]*' "$ROOT/.mvn/maven.config" 2> /dev/null | head -1 | cut -d= -f2-)
if [ -z "$VERSION" ]; then
    echo "$ROOT/.mvn/maven.config sets no -Drevision, so the version of the snapshot of evoal-core is not known and its commit is not compared"
    exit 0
fi
REPOSITORY=$(printf '%s\n' "${MAVEN_OPTS:-}" | grep -o -e '-Dmaven\.repo\.local=[^ ]*' | head -1 | cut -d= -f2-)
REPOSITORY="${REPOSITORY:-$HOME/.m2/repository}"
JAR="$REPOSITORY/de/evoal/core.main/$VERSION/core.main-$VERSION.jar"
if [ ! -f "$JAR" ]; then
    echo "The local Maven repository has no core.main jar of $VERSION ($JAR), perhaps Maven failed before it resolved the snapshot of evoal-core, so its commit is not compared with that of evoal-lang"
    exit 0
fi
SNAPSHOT_COMMIT=$(unzip -p "$JAR" META-INF/evoal/build.properties 2> /dev/null | sed -n 's/^git\.commit\.id=//p' | tr -d '\r' | head -1)
if [ -z "$SNAPSHOT_COMMIT" ]; then
    echo "$JAR has no git.commit.id in META-INF/evoal/build.properties, so its commit is not compared with that of evoal-lang"
    exit 0
fi

if [ "$SNAPSHOT_COMMIT" = "$LANG_COMMIT" ]; then
    echo "The snapshot of evoal-core (core.main $VERSION) and evoal-lang come from the same commit $SNAPSHOT_COMMIT of evoal-core."
else
    echo "Warning: the snapshot of evoal-core and evoal-lang come from two commits of evoal-core."
    echo "  The snapshot (core.main $VERSION, $JAR) comes from commit $SNAPSHOT_COMMIT."
    echo "  evoal-lang (evoal-develop/develop/evoal-lang.zip) comes from commit $LANG_COMMIT."
    echo "  Most likely a pipeline of evoal-core's develop deployed or uploaded while this job ran. The integration tests then ran evoal-lang of another state than the Java side of EvoAl, and failures can come from that. A rerun of the job usually helps."
    echo "  Otherwise Maven may not have resolved the snapshot in this job (e.g. a failed -U resolution), so the jar in the local Maven repository comes from an earlier pipeline."
fi
exit 0
