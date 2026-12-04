#!/usr/bin/env bash
#
# Packs the folder evoal/ of create-release.sh as the archive of a release
#   (evoal-benchmark-suites-<version>.zip), which users unzip and copy into their EvoAl installation.
#   zip stores the file modes (jar does not), so the folder gets fixed ones first: folders and files
#   with an execute bit 755, other files 644, whatever the umask of the job. The execute bits come
#   from git. The archive is then checked: every script (*.sh, wherever it is) is executable for
#   everyone, and no entry is writable for group or others.
#
# The check follows the one of evoal-core's ci/create-and-upload-release.sh (change both together).
#   Core's check covers the scripts in bin/ only, this one all scripts, because users run the
#   examples of the suites by their path.
#
# Needs bash, zip and zipinfo (Info-ZIP's unzip package).
#
# Usage: ci/create-archive.sh <folder evoal/ of create-release.sh> <archive>.zip
#   The folder is a relative path, so that the entries of the archive start with it.
#
set -euo pipefail

FOLDER=${1:?Usage: $0 <folder evoal/> <archive>}
ARCHIVE=${2:?Usage: $0 <folder evoal/> <archive>}

if [ ! -d "$FOLDER" ] || [ "${FOLDER#/}" != "$FOLDER" ]; then
    echo "$FOLDER is not a relative path of a folder" >&2
    exit 1
fi
# zip would add .zip to another name, and zipinfo would not find the archive
if [ "${ARCHIVE%.zip}" = "$ARCHIVE" ]; then
    echo "$ARCHIVE does not end with .zip" >&2
    exit 1
fi

rm -f "$ARCHIVE"
chmod -R u=rwX,go=rX "$FOLDER"
zip -q -r "$ARCHIVE" "$FOLDER"

# zipinfo lists every entry with its mode in the first column and its name last. The grep keeps the
#   entry lines (it always matches), awk selects the violations, so an empty selection is no error.
MODES=$(zipinfo "$ARCHIVE" | grep -E '^[-d][-rwx]{9} ')
NOT_EXECUTABLE=$(echo "$MODES" | awk '$NF ~ /\.sh$/ && $1 != "-rwxr-xr-x" { print $NF }')
WRITABLE=$(echo "$MODES" | awk 'substr($1, 6, 1) == "w" || substr($1, 9, 1) == "w" { print $NF }')
if [ -n "$NOT_EXECUTABLE" ] || [ -n "$WRITABLE" ]; then
    echo "$ARCHIVE has wrong file modes:" >&2
    if [ -n "$NOT_EXECUTABLE" ]; then
        echo "  scripts that are not -rwxr-xr-x:" >&2
        echo "$NOT_EXECUTABLE" | sed 's/^/    /' >&2
    fi
    if [ -n "$WRITABLE" ]; then
        echo "  entries writable for group or others:" >&2
        echo "$WRITABLE" | sed 's/^/    /' >&2
    fi
    exit 1
fi
echo "Created $ARCHIVE"
