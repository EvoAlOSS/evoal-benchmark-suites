#!/bin/bash
#
# Fills a folder with the Node.js (node/) and the evoal-lang (language-server/evoal-lang.cjs) of
#   evoal-core and prints the absolute path of the folder, and only that, on standard output. Messages
#   go to standard error. From evoal-core 2027.4 on, an EvoAl run reads its configuration through
#   evoal-lang, which it starts with the Node.js of the installation or of the folder that
#   EVOAL_LANG_HOME names. The integration tests start EvoAl from Maven artefacts, which have neither,
#   so they need EVOAL_LANG_HOME set to this folder.
#
# The source follows the EvoAl that the build uses:
#   - EVOAL_PACKAGE_VERSION set (a release tag) or EVOAL_REGISTRY=release (the branch release,
#     merge requests into it and test tags): node/ and language-server/ of evoal-core's package of
#     ci/evoal-package.sh, i.e. of the release EVOAL_PACKAGE_VERSION, otherwise the nightly package.
#   - otherwise (develop, merge requests into it, other branches and outside CI): language-server/ of
#     the zip evoal-develop/develop/evoal-lang.zip of evoal-core's generic package registry and node/
#     of the nightly package. evoal-core's job evoal:release uploads the zip on every push to develop
#     right after the deploy of the snapshot that the build uses (evoal-core's
#     ci/upload-evoal-lang.sh), so both normally come from the same state. The zip holds
#     evoal-develop.txt with the commit, the version and the pipeline of evoal-core, which the script
#     logs and keeps as evoal-develop.txt in the folder, so that ci/compare-evoal-lang-commit.sh can
#     compare the commit with that of the snapshot after Maven (without them, it only warns on standard
#     error and keeps no evoal-develop.txt). The suites depend on this path: without the upload of
#     evoal-core, the script fails. The Node.js of the packages changes only with the pin of evoal-core
#     (ci/node/SHASUMS256.txt), so the nightly package can bring an older Node.js than the one that
#     evoal-core's develop pins.
#
# The script logs the version of the Node.js (node --version) next to the source. If the Node.js does
#   not run on the machine, it says so and goes on.
#
# The platform comes from uname, as in evoal-core's ci/create-release.sh: linux-x86_64, linux-arm64,
#   macosx-arm64 or macosx-x86_64. The zip of evoal-develop/develop is the same for every platform.
#
# The downloads authenticate as ci/evoal-package.sh describes (the job token in CI, outside CI
#   GITLAB_TOKEN if it is set). The script replaces node/, language-server/ and evoal-develop.txt in
#   the folder and leaves the rest of it as it is. ci/download-evoal-lang-test.sh tests it.
#
# Needs bash, curl and unzip.
#
# Usage: EVOAL_LANG_HOME=$(ci/download-evoal-lang.sh <folder>)
#
set -euo pipefail

if [ $# -ne 1 ] || [ -z "$1" ]; then
    echo "Usage: $0 <folder>" >&2
    exit 1
fi
for TOOL in curl unzip; do
    if ! command -v "$TOOL" > /dev/null 2>&1; then
        echo "$0 needs $TOOL, which is not installed" >&2
        exit 1
    fi
done

case "$(uname -s)-$(uname -m)" in
    Linux-x86_64) PLATFORM=linux-x86_64 ;;
    Linux-aarch64|Linux-arm64) PLATFORM=linux-arm64 ;;
    Darwin-arm64) PLATFORM=macosx-arm64 ;;
    Darwin-x86_64) PLATFORM=macosx-x86_64 ;;
    *) echo "There is no package of EvoAl with Node.js for $(uname -s) on $(uname -m)" >&2; exit 1 ;;
esac

# shellcheck source=ci/evoal-package.sh
source "$(dirname "$0")/evoal-package.sh"

mkdir -p "$1"
FOLDER=$(cd "$1" && pwd)

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

# Downloads the URL into the file of WORK. If it fails, prints the hint, if given, and a hint at
#   GITLAB_TOKEN.
download() {
    echo "Downloading $1" >&2
    if ! evoal_download "$1" "$WORK/$2"; then
        echo "The download of $1 failed.${3:+ $3}" >&2
        echo "Outside CI, set GITLAB_TOKEN if it needs authentication (see ci/evoal-package.sh)." >&2
        exit 1
    fi
}

# Unzips the entries of the patterns of the archive in WORK into a folder of WORK. An archive without
#   such entries is no error here (unzip's exit code 11), the checks below name what is missing.
extract() {
    local archive="$1"
    local folder="$2"
    shift 2
    local status=0

    unzip -q "$WORK/$archive" "$@" -d "$WORK/$folder" || status=$?
    if [ "$status" -ne 0 ] && [ "$status" -ne 11 ]; then
        echo "unzip of $archive failed with exit code $status" >&2
        exit 1
    fi
}

RELEASE=false
if [ -n "${EVOAL_PACKAGE_VERSION:-}" ] || [ "${EVOAL_REGISTRY:-}" = "release" ]; then
    RELEASE=true
fi

PACKAGE_URL=$(evoal_package_url "$PLATFORM")
download "$PACKAGE_URL" package.zip
if [ "$RELEASE" = true ]; then
    echo "Node.js and evoal-lang of the package $PACKAGE_URL" >&2
    extract package.zip package '*/node/*' '*/language-server/*'
else
    echo "Node.js of the package $PACKAGE_URL" >&2
    extract package.zip package '*/node/*'
fi

# the package holds one folder, the installation
INSTALLATION=$(find "$WORK/package" -mindepth 1 -maxdepth 1 -type d 2> /dev/null | head -1)
if [ -z "$INSTALLATION" ] || [ ! -x "$INSTALLATION/node/bin/node" ]; then
    echo "The package $PACKAGE_URL has no Node.js (node/bin/node)" >&2
    exit 1
fi
# the version of the Node.js for the log, if it runs on this machine
if NODE_VERSION=$("$INSTALLATION/node/bin/node" --version 2> /dev/null); then
    NODE_LINE="Node.js of the package: $NODE_VERSION (node --version)"
else
    NODE_LINE="Node.js of the package: version not known, as node --version does not run on this machine"
fi

if [ "$RELEASE" = true ]; then
    LANGUAGE_SERVER="$INSTALLATION/language-server"
    LANGUAGE_SERVER_URL="$PACKAGE_URL"
else
    LANGUAGE_SERVER_URL="$EVOAL_CORE_API/packages/generic/evoal-develop/develop/evoal-lang.zip"
    download "$LANGUAGE_SERVER_URL" evoal-lang.zip \
        "If it is not found (404): evoal-core's job evoal:release uploads it on every push to develop (evoal-core's ci/upload-evoal-lang.sh), so that upload may be missing."
    extract evoal-lang.zip develop 'language-server/*' evoal-develop.txt
    LANGUAGE_SERVER="$WORK/develop/language-server"
    # the state of evoal-core that the zip comes from, only the lines that evoal-core writes, for the
    #   log and ci/compare-evoal-lang-commit.sh
    if grep -E '^(commit|version|pipeline)=' "$WORK/develop/evoal-develop.txt" > "$WORK/develop.txt" 2> /dev/null; then
        echo "evoal-lang of evoal-core's develop (evoal-develop/develop/evoal-lang.zip), its evoal-develop.txt:" >&2
        sed 's/^/  /' "$WORK/develop.txt" >&2
    else
        echo "Warning: $LANGUAGE_SERVER_URL names no state of evoal-core (no commit, version or pipeline in evoal-develop.txt), the log cannot show which state its evoal-lang comes from" >&2
    fi
fi
echo "$NODE_LINE" >&2
if [ ! -f "$LANGUAGE_SERVER/evoal-lang.cjs" ]; then
    echo "$LANGUAGE_SERVER_URL has no evoal-lang (language-server/evoal-lang.cjs)" >&2
    exit 1
fi

rm -rf "$FOLDER/node" "$FOLDER/language-server" "$FOLDER/evoal-develop.txt"
mv "$INSTALLATION/node" "$FOLDER/node"
mv "$LANGUAGE_SERVER" "$FOLDER/language-server"
# the state of evoal-core of the develop path, for ci/compare-evoal-lang-commit.sh
if [ -s "$WORK/develop.txt" ]; then
    mv "$WORK/develop.txt" "$FOLDER/evoal-develop.txt"
fi

echo "$FOLDER"
