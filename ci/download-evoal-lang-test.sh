#!/bin/bash
#
# Tests ci/download-evoal-lang.sh with a stub curl and a stub uname in front of the PATH and with zips
#   that the test builds in a temporary folder, as the packages of evoal-core are large and the script
#   takes them from a registry. The stub curl logs the URL and the header of each request, answers a
#   URL of a package or of the zip evoal-develop/develop/evoal-lang.zip with the zip that the case
#   names (STUB_NIGHTLY, STUB_RELEASE, STUB_DEVELOP, 404 if the case names none) and, with
#   STUB_REDIRECT, answers every request to the registry with a redirect to another host, as GitLab
#   does for object storage. The stub uname reports Linux on x86_64 unless the case says otherwise.
#
# The cases: the source per pipeline (a release tag, a test tag, the branch release and a merge request
#   into it take node/ and language-server/ of the package, develop, a merge request into it and a run
#   outside CI take node/ of the nightly package and language-server/ of evoal-develop/develop), the
#   platform from uname, the exit code 11 of unzip for a zip without evoal-develop.txt, which only
#   warns, a package without node/ and a zip or package without evoal-lang.cjs, which fail, a broken
#   zip, a missing zip (404), a redirect, which is followed without the token, a Node.js that does not
#   run on the machine, which only the log names, a relative folder, and that only the absolute folder
#   goes to standard output.
#
# Needs bash, zip and unzip.
#
# Usage: ci/download-evoal-lang-test.sh
#
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
if ! command -v zip > /dev/null 2>&1; then
    echo "$0 needs zip, which is not installed" >&2
    exit 1
fi

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

TOKEN="test-token-4711"
API="https://gitlab.example/api/v4"
PACKAGES="$API/projects/30380/packages/generic"
NIGHTLY_URL="$PACKAGES/evoal-nightly/nightly/evoal-nightly-linux-x86_64.zip"
RELEASE_URL="$PACKAGES/evoal-release/2027.4.0/evoal-2027.4.0-linux-x86_64.zip"
DEVELOP_URL="$PACKAGES/evoal-develop/develop/evoal-lang.zip"
COMMIT="0123456789abcdef0123456789abcdef01234567"
STATE="commit=$COMMIT
version=2027.4.0-rc1-SNAPSHOT
pipeline=https://gitlab.example/evoal/source/evoal-core/-/pipelines/1"
FAILURES=0

mkdir -p "$WORK/bin" "$WORK/zips"
cat > "$WORK/bin/curl" << 'EOF'
#!/bin/bash
output=""
url=""
write_out=false
header="none"
while [ $# -gt 0 ]; do
    case "$1" in
        --output) output="$2"; shift 2 ;;
        --header)
            if [ "$2" = "@-" ]; then header=$(cat); else header="$2"; fi
            shift 2 ;;
        --write-out) write_out=true; shift 2 ;;
        --retry) shift 2 ;;
        -*) shift ;;
        *) url="$1"; shift ;;
    esac
done
echo "$url header=$header" >> "$STUB_LOG"
if [ -n "${STUB_REDIRECT:-}" ] && [[ "$url" == https://gitlab.example/* ]]; then
    : > "$output"
    if [ "$write_out" = true ]; then printf '302 https://storage.example/%s' "${url#https://gitlab.example/}"; fi
    exit 0
fi
case "$url" in
    */evoal-nightly/nightly/evoal-nightly-*.zip) zip="${STUB_NIGHTLY:-}" ;;
    */evoal-release/*) zip="${STUB_RELEASE:-}" ;;
    */evoal-develop/develop/evoal-lang.zip) zip="${STUB_DEVELOP:-}" ;;
    *) zip="" ;;
esac
if [ -z "$zip" ]; then
    echo "curl: (22) The requested URL returned error: 404" >&2
    exit 22
fi
cp "$STUB_ZIPS/$zip" "$output"
if [ "$write_out" = true ]; then printf '200 '; fi
EOF
cat > "$WORK/bin/uname" << 'EOF'
#!/bin/bash
case "$1" in
    -s) echo "${STUB_UNAME_S:-Linux}" ;;
    -m) echo "${STUB_UNAME_M:-x86_64}" ;;
    *) echo "unexpected uname call: $*" >&2; exit 9 ;;
esac
EOF
chmod +x "$WORK/bin/curl" "$WORK/bin/uname"

# zip <name> <folder of WORK/content>: zips the content of the folder as WORK/zips/<name>
make_zip() {
    (cd "$WORK/content/$2" && zip -q -r "$WORK/zips/$1" .)
}

# node <file> <output> [exit code]: a Node.js that prints its version
node_stub() {
    mkdir -p "$(dirname "$1")"
    printf '#!/bin/sh\necho %s\nexit %s\n' "$2" "${3:-0}" > "$1"
    chmod 755 "$1"
}

# lang <file> <text>: an evoal-lang.cjs that names where it comes from
lang_stub() {
    mkdir -p "$(dirname "$1")"
    echo "// $2" > "$1"
}

C="$WORK/content"
node_stub "$C/nightly/evoal-nightly-linux-x86_64/node/bin/node" v24.0.0-nightly
lang_stub "$C/nightly/evoal-nightly-linux-x86_64/language-server/evoal-lang.cjs" nightly
mkdir -p "$C/nightly/evoal-nightly-linux-x86_64/bin"
echo "not extracted" > "$C/nightly/evoal-nightly-linux-x86_64/bin/evoal-search.sh"
make_zip nightly.zip nightly

node_stub "$C/release/evoal-2027.4.0-linux-x86_64/node/bin/node" v24.0.0-release
lang_stub "$C/release/evoal-2027.4.0-linux-x86_64/language-server/evoal-lang.cjs" release
make_zip release.zip release

lang_stub "$C/develop/language-server/evoal-lang.cjs" develop
printf '%s\nother=not kept\n' "$STATE" > "$C/develop/evoal-develop.txt"
make_zip develop.zip develop

lang_stub "$C/develop-no-txt/language-server/evoal-lang.cjs" develop
make_zip develop-no-txt.zip develop-no-txt

lang_stub "$C/develop-no-state/language-server/evoal-lang.cjs" develop
echo "other=no state" > "$C/develop-no-state/evoal-develop.txt"
make_zip develop-no-state.zip develop-no-state

lang_stub "$C/develop-no-cjs/language-server/main.cjs" develop
echo "$STATE" > "$C/develop-no-cjs/evoal-develop.txt"
make_zip develop-no-cjs.zip develop-no-cjs

lang_stub "$C/no-node/evoal-nightly-linux-x86_64/language-server/evoal-lang.cjs" nightly
make_zip no-node.zip no-node

node_stub "$C/no-lang/evoal-2027.4.0-linux-x86_64/node/bin/node" v24.0.0-release
make_zip no-lang.zip no-lang

node_stub "$C/broken-node/evoal-nightly-linux-x86_64/node/bin/node" "cannot execute binary file" 126
lang_stub "$C/broken-node/evoal-nightly-linux-x86_64/language-server/evoal-lang.cjs" nightly
make_zip broken-node.zip broken-node

echo "not a zip" > "$WORK/zips/broken.zip"

# run <case> [variable=value ...] -- <arguments>: runs the script for the case in its own folder with
#   the stubs first on the PATH, without the variables of a CI job, with the nightly package and the
#   zip of develop unless the case sets STUB_NIGHTLY or STUB_DEVELOP. Leaves the exit code in
#   $WORK/<case>/code, standard output in $WORK/<case>/stdout and standard error in
#   $WORK/<case>/stderr.
run() {
    local name=$1
    shift
    local settings=()
    while [ "$1" != "--" ]; do
        settings+=("$1")
        shift
    done
    shift
    mkdir -p "$WORK/$name"
    : > "$WORK/$name/log"
    local code=0
    (cd "$WORK/$name" && env -u CI_JOB_TOKEN -u GITLAB_TOKEN -u EVOAL_PACKAGE_VERSION -u EVOAL_REGISTRY \
        -u CI_COMMIT_TAG -u CI_COMMIT_BRANCH -u CI_MERGE_REQUEST_TARGET_BRANCH_NAME \
        -u STUB_RELEASE -u STUB_REDIRECT -u STUB_UNAME_S -u STUB_UNAME_M \
        PATH="$WORK/bin:$PATH" CI_API_V4_URL="$API" STUB_LOG="$WORK/$name/log" STUB_ZIPS="$WORK/zips" \
        STUB_NIGHTLY=nightly.zip STUB_DEVELOP=develop.zip ${settings[@]+"${settings[@]}"} \
        bash "$HERE/download-evoal-lang.sh" "$@") \
        < /dev/null > "$WORK/$name/stdout" 2> "$WORK/$name/stderr" || code=$?
    echo "$code" > "$WORK/$name/code"
}

# check <case> <description> <condition...>: counts a failure if the condition fails
check() {
    local name=$1 description=$2
    shift 2
    if "$@"; then
        echo "ok $name: $description"
    else
        echo "FAILED $name: $description" >&2
        echo "  standard output:" >&2
        sed 's/^/    /' "$WORK/$name/stdout" >&2
        echo "  standard error:" >&2
        sed 's/^/    /' "$WORK/$name/stderr" >&2
        echo "  requests:" >&2
        sed 's/^/    /' "$WORK/$name/log" >&2
        FAILURES=$((FAILURES + 1))
    fi
}

failed() { [ "$(cat "$WORK/$1/code")" != "0" ]; }
succeeded() { [ "$(cat "$WORK/$1/code")" = "0" ]; }
says() { grep -q -F -- "$2" "$WORK/$1/stderr"; }
# the URLs that the case requested, one per line
requested() { [ "$(cut -d' ' -f1 "$WORK/$1/log")" = "$2" ]; }
# standard output is the absolute folder and nothing else
prints_only() { [ "$(cat "$WORK/$1/stdout")" = "$2" ] && [ "$(wc -l < "$WORK/$1/stdout")" -eq 1 ]; }
prints_nothing() { [ ! -s "$WORK/$1/stdout" ]; }
lang_from() { [ "$(cat "$WORK/$1/lang/language-server/evoal-lang.cjs")" = "// $2" ]; }
node_from() { [ "$("$WORK/$1/lang/node/bin/node")" = "$2" ]; }
state_kept() { [ "$(cat "$WORK/$1/lang/evoal-develop.txt")" = "$STATE" ]; }
no_state() { [ ! -e "$WORK/$1/lang/evoal-develop.txt" ]; }
token_not_printed() { ! grep -q -F -- "$TOKEN" "$WORK/$1/stdout" "$WORK/$1/stderr"; }
headers() { [ "$(cut -d' ' -f2- "$WORK/$1/log" | sort -u)" = "$2" ]; }

# develop, a merge request into it (the workflow sets no EVOAL_REGISTRY) and a run outside CI
for CASE in develop:CI_COMMIT_BRANCH=develop merge-request-develop:CI_MERGE_REQUEST_TARGET_BRANCH_NAME=develop; do
    NAME=${CASE%%:*}
    run "$NAME" CI_JOB_TOKEN="$TOKEN" "${CASE#*:}" -- "$WORK/$NAME/lang"
    check "$NAME" "succeeds" succeeded "$NAME"
    check "$NAME" "prints only the folder" prints_only "$NAME" "$WORK/$NAME/lang"
    check "$NAME" "takes the nightly package and the zip of develop" requested "$NAME" "$NIGHTLY_URL
$DEVELOP_URL"
    check "$NAME" "evoal-lang of the zip of develop" lang_from "$NAME" develop
    check "$NAME" "Node.js of the nightly package" node_from "$NAME" v24.0.0-nightly
    check "$NAME" "does not extract the rest of the package" [ ! -e "$WORK/$NAME/lang/bin" ]
    check "$NAME" "logs the commit, version and pipeline" says "$NAME" "  $(echo "$STATE" | head -1)"
    check "$NAME" "logs the version of Node.js" says "$NAME" "Node.js of the package: v24.0.0-nightly (node --version)"
    check "$NAME" "keeps commit, version and pipeline in evoal-develop.txt" state_kept "$NAME"
    check "$NAME" "sends the job token" headers "$NAME" "header=JOB-TOKEN: $TOKEN"
    check "$NAME" "does not print the token" token_not_printed "$NAME"
done

run outside-ci -- "$WORK/outside-ci/lang"
check outside-ci "succeeds" succeeded outside-ci
check outside-ci "takes the nightly package and the zip of develop" requested outside-ci "$NIGHTLY_URL
$DEVELOP_URL"
check outside-ci "sends no token" headers outside-ci "header=none"

run gitlab-token GITLAB_TOKEN="$TOKEN" -- "$WORK/gitlab-token/lang"
check gitlab-token "succeeds" succeeded gitlab-token
check gitlab-token "sends GITLAB_TOKEN as a bearer token" headers gitlab-token "header=Authorization: Bearer $TOKEN"
check gitlab-token "does not print the token" token_not_printed gitlab-token

# a release tag (benchmarks:verify sets EVOAL_PACKAGE_VERSION), into a folder of an earlier develop run
mkdir -p "$WORK/tag/lang/node/old" "$WORK/tag/lang/language-server/old"
echo "$STATE" > "$WORK/tag/lang/evoal-develop.txt"
echo "kept" > "$WORK/tag/lang/other.txt"
run tag CI_COMMIT_TAG=2027.4.0 EVOAL_PACKAGE_VERSION=2027.4.0 STUB_RELEASE=release.zip -- "$WORK/tag/lang"
check tag "succeeds" succeeded tag
check tag "prints only the folder" prints_only tag "$WORK/tag/lang"
check tag "takes only the package of the release" requested tag "$RELEASE_URL"
check tag "evoal-lang of the package" lang_from tag release
check tag "Node.js of the package" node_from tag v24.0.0-release
check tag "names the package" says tag "Node.js and evoal-lang of the package $RELEASE_URL"
check tag "logs the version of Node.js" says tag "Node.js of the package: v24.0.0-release (node --version)"
check tag "replaces node/" [ ! -e "$WORK/tag/lang/node/old" ]
check tag "replaces language-server/" [ ! -e "$WORK/tag/lang/language-server/old" ]
check tag "removes the evoal-develop.txt of the earlier run" no_state tag
check tag "leaves the rest of the folder" [ "$(cat "$WORK/tag/lang/other.txt")" = "kept" ]

# a test tag, the branch release and a merge request into it (the workflow sets EVOAL_REGISTRY=release)
for CASE in test-tag:CI_COMMIT_TAG=2027.4.0-test.1 release:CI_COMMIT_BRANCH=release merge-request-release:CI_MERGE_REQUEST_TARGET_BRANCH_NAME=release; do
    NAME=${CASE%%:*}
    run "$NAME" EVOAL_REGISTRY=release "${CASE#*:}" -- "$WORK/$NAME/lang"
    check "$NAME" "succeeds" succeeded "$NAME"
    check "$NAME" "prints only the folder" prints_only "$NAME" "$WORK/$NAME/lang"
    check "$NAME" "takes only the nightly package" requested "$NAME" "$NIGHTLY_URL"
    check "$NAME" "evoal-lang of the nightly package" lang_from "$NAME" nightly
    check "$NAME" "Node.js of the nightly package" node_from "$NAME" v24.0.0-nightly
    check "$NAME" "keeps no evoal-develop.txt" no_state "$NAME"
done

run linux-arm64 STUB_UNAME_M=aarch64 -- "$WORK/linux-arm64/lang"
check linux-arm64 "takes the package of linux-arm64" requested linux-arm64 "${NIGHTLY_URL%-linux-x86_64.zip}-linux-arm64.zip
$DEVELOP_URL"
run macos STUB_UNAME_S=Darwin STUB_UNAME_M=arm64 -- "$WORK/macos/lang"
check macos "takes the package of macosx-arm64" requested macos "${NIGHTLY_URL%-linux-x86_64.zip}-macosx-arm64.zip
$DEVELOP_URL"
run other-platform STUB_UNAME_S=FreeBSD -- "$WORK/other-platform/lang"
check other-platform "fails" failed other-platform
check other-platform "names the platform" says other-platform "There is no package of EvoAl with Node.js for FreeBSD on x86_64"
check other-platform "downloads nothing" [ ! -s "$WORK/other-platform/log" ]

# the zip has no evoal-develop.txt: unzip ends with exit code 11, which the script tolerates
run no-state-file STUB_DEVELOP=develop-no-txt.zip -- "$WORK/no-state-file/lang"
check no-state-file "succeeds" succeeded no-state-file
check no-state-file "prints only the folder" prints_only no-state-file "$WORK/no-state-file/lang"
check no-state-file "warns" says no-state-file "Warning: $DEVELOP_URL names no state of evoal-core"
check no-state-file "evoal-lang of the zip of develop" lang_from no-state-file develop
check no-state-file "keeps no evoal-develop.txt" no_state no-state-file

run no-state STUB_DEVELOP=develop-no-state.zip -- "$WORK/no-state/lang"
check no-state "succeeds" succeeded no-state
check no-state "warns" says no-state "Warning: $DEVELOP_URL names no state of evoal-core"
check no-state "keeps no evoal-develop.txt" no_state no-state

run no-node STUB_NIGHTLY=no-node.zip -- "$WORK/no-node/lang"
check no-node "fails" failed no-node
check no-node "names the missing Node.js" says no-node "The package $NIGHTLY_URL has no Node.js (node/bin/node)"
check no-node "prints nothing" prints_nothing no-node
check no-node "leaves no Node.js" [ ! -e "$WORK/no-node/lang/node" ]

run no-lang-develop STUB_DEVELOP=develop-no-cjs.zip -- "$WORK/no-lang-develop/lang"
check no-lang-develop "fails" failed no-lang-develop
check no-lang-develop "names the missing evoal-lang" says no-lang-develop "$DEVELOP_URL has no evoal-lang (language-server/evoal-lang.cjs)"
check no-lang-develop "prints nothing" prints_nothing no-lang-develop
check no-lang-develop "leaves no evoal-lang" [ ! -e "$WORK/no-lang-develop/lang/language-server" ]

# a package without language-server/: unzip ends with exit code 11, the check names what is missing
run no-lang-release EVOAL_PACKAGE_VERSION=2027.4.0 STUB_RELEASE=no-lang.zip -- "$WORK/no-lang-release/lang"
check no-lang-release "fails" failed no-lang-release
check no-lang-release "names the missing evoal-lang" says no-lang-release "$RELEASE_URL has no evoal-lang (language-server/evoal-lang.cjs)"
check no-lang-release "prints nothing" prints_nothing no-lang-release

run broken-zip STUB_DEVELOP=broken.zip -- "$WORK/broken-zip/lang"
check broken-zip "fails" failed broken-zip
check broken-zip "names unzip" says broken-zip "unzip of evoal-lang.zip failed with exit code"
check broken-zip "prints nothing" prints_nothing broken-zip

run missing-zip STUB_DEVELOP= -- "$WORK/missing-zip/lang"
check missing-zip "fails" failed missing-zip
check missing-zip "names the upload of evoal-core" says missing-zip "If it is not found (404): evoal-core's job evoal:release uploads it on every push to develop"
check missing-zip "names GITLAB_TOKEN" says missing-zip "Outside CI, set GITLAB_TOKEN"
check missing-zip "prints nothing" prints_nothing missing-zip

run redirect CI_JOB_TOKEN="$TOKEN" STUB_REDIRECT=1 -- "$WORK/redirect/lang"
check redirect "succeeds" succeeded redirect
check redirect "prints only the folder" prints_only redirect "$WORK/redirect/lang"
check redirect "sends the token to the registry only, not to the host of the redirect" [ "$(cat "$WORK/redirect/log")" = "$NIGHTLY_URL header=JOB-TOKEN: $TOKEN
https://storage.example/${NIGHTLY_URL#https://gitlab.example/} header=none
$DEVELOP_URL header=JOB-TOKEN: $TOKEN
https://storage.example/${DEVELOP_URL#https://gitlab.example/} header=none" ]
check redirect "evoal-lang of the zip of develop" lang_from redirect develop
check redirect "does not print the token" token_not_printed redirect

run node-does-not-run STUB_NIGHTLY=broken-node.zip -- "$WORK/node-does-not-run/lang"
check node-does-not-run "succeeds" succeeded node-does-not-run
check node-does-not-run "says that the version is not known" says node-does-not-run "Node.js of the package: version not known, as node --version does not run on this machine"
check node-does-not-run "prints only the folder" prints_only node-does-not-run "$WORK/node-does-not-run/lang"

mkdir -p "$WORK/relative"
run relative -- sub/lang
check relative "succeeds" succeeded relative
check relative "prints the absolute folder" prints_only relative "$(cd "$WORK/relative/sub/lang" && pwd)"

run no-argument --
check no-argument "fails" failed no-argument
check no-argument "prints the usage" says no-argument "Usage: "
check no-argument "prints nothing" prints_nothing no-argument
check no-argument "downloads nothing" [ ! -s "$WORK/no-argument/log" ]

if [ "$FAILURES" -gt 0 ]; then
    echo "$FAILURES checks of download-evoal-lang.sh failed" >&2
    exit 1
fi
echo "All checks of download-evoal-lang.sh work"
