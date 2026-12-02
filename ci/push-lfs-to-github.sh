#!/bin/bash
#
# Pushes the Git LFS objects of the current ref to the public copy of this repository on GitHub. The
#   push mirror of GitLab copies the code over SSH (as for evoal-core), which does not transfer Git
#   LFS objects, so this script does it over HTTPS. GitHub accepts an object only once, so the script
#   uploads the objects that GitHub does not have yet.
#
# Needs bash, git, git-lfs, a clone with the whole history (GIT_DEPTH: 0) and the variables
#   GITHUB_REPOSITORY (e.g. EvoAlOSS/evoal-benchmark-suites) and GITHUB_TOKEN (fine-grained token,
#   contents read and write on that repository only).
#
# Usage: ci/push-lfs-to-github.sh
#
set -euo pipefail

: "${GITHUB_REPOSITORY:?GITHUB_REPOSITORY is not set}"
: "${GITHUB_TOKEN:?GITHUB_TOKEN is not set}"
REF=${CI_COMMIT_TAG:-${CI_COMMIT_BRANCH:?neither CI_COMMIT_TAG nor CI_COMMIT_BRANCH is set}}
# the commit, since the CI checks out a detached HEAD without the branch
COMMIT=${CI_COMMIT_SHA:?CI_COMMIT_SHA is not set}

# the objects of every commit of the ref, also of its history, which the copy on GitHub has as well
git lfs fetch --all origin "$COMMIT"

# the token in the remote's URL, never printed (no tracing, git prints URLs without the password). The
#   trap removes the remote also when the push fails, so the token does not stay in .git/config.
set +x
git remote remove github 2> /dev/null || true
trap 'git remote remove github 2> /dev/null || true' EXIT
git remote add github "https://x-access-token:${GITHUB_TOKEN}@github.com/${GITHUB_REPOSITORY}.git"
git lfs push --all github "$COMMIT"

echo "Pushed the Git LFS objects of $REF to github.com/$GITHUB_REPOSITORY"
