#!/bin/bash
#
# The choice and the download of evoal-core's platform package, sourced by ci/smoke-test.sh and
#   ci/download-evoal-lang.sh.
#
# The package is evoal-core's package of the version EVOAL_PACKAGE_VERSION (the tag of a release,
#   evoal-release/<version>), otherwise its nightly package (the branch release of evoal-core,
#   evoal-nightly/nightly).
#
# A download authenticates with the job token in CI (CI_JOB_TOKEN). Outside CI, it sends GITLAB_TOKEN
#   as a bearer token if the variable is set (a personal access token with the scope read_api), in
#   case the package registry of evoal-core needs one. curl reads the header from standard input, so
#   that the token does not show on the command line. Only the first request sends it: curl would pass
#   a header like JOB-TOKEN on to another host, so a redirect (to object storage, for instance) is
#   fetched with a second request without a token. Both requests retry up to three times.
#

# the API of evoal-core (project 30380)
EVOAL_CORE_API="${CI_API_V4_URL:-https://gitlab.informatik.uni-bremen.de/api/v4}/projects/30380"

# Prints the URL of the package for a platform (linux-x86_64, linux-arm64, macosx-arm64,
#   macosx-x86_64, windows-x86_64).
evoal_package_url() {
    local platform="$1"
    local packages="$EVOAL_CORE_API/packages/generic"

    if [ -n "${EVOAL_PACKAGE_VERSION:-}" ]; then
        echo "$packages/evoal-release/$EVOAL_PACKAGE_VERSION/evoal-$EVOAL_PACKAGE_VERSION-$platform.zip"
    else
        echo "$packages/evoal-nightly/nightly/evoal-nightly-$platform.zip"
    fi
}

# Downloads the URL into the file. Fails if the server answers with an error.
evoal_download() {
    local url="$1"
    local file="$2"
    local header=""
    local authentication=()
    local response

    if [ -n "${CI_JOB_TOKEN:-}" ]; then
        header="JOB-TOKEN: $CI_JOB_TOKEN"
    elif [ -n "${GITLAB_TOKEN:-}" ]; then
        header="Authorization: Bearer $GITLAB_TOKEN"
    fi
    if [ -n "$header" ]; then
        authentication=(--header @-)
    fi
    # the first request with the token, without following a redirect (the expansion keeps an empty
    #   array working with set -u in the bash 3.2 of macOS)
    response=$(printf '%s\n' "$header" |
        curl --fail --silent --show-error --retry 3 --retry-all-errors \
             ${authentication[@]+"${authentication[@]}"} \
             --output "$file" --write-out '%{http_code} %{redirect_url}' "$url") || return 1
    case "$response" in
        3??\ ?*)
            # the redirect without a token
            curl --fail --silent --show-error --retry 3 --retry-all-errors --location \
                 --output "$file" "${response#* }"
            ;;
        3*)
            echo "$url redirects without a location" >&2
            return 1
            ;;
    esac
}
