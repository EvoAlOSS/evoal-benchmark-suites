"""Publishes the release of a tag on the public copy of this repository on GitHub.

The tag pipeline runs it after the archive of the release is built:

1. The release notes come from GitLab's changelog API, as for evoal-core: the commits' "Changelog:"
   trailers from the previous tag (or, for the first release, from the first commit) to the tag's
   commit. Their references point to the private GitLab project, so links become plain text and "#n"
   becomes "evoal-benchmark-suites#n", which does not link to GitHub's issue n.
2. The push mirror of GitLab copies the tag to GitHub within minutes. The script waits until the tag
   is there and points to the tag's commit, because GitHub would otherwise create the tag itself, on
   the head of the default branch.
3. It creates the GitHub release of the tag as a draft, or takes the existing one (a retried job),
   uploads the archive, replacing an asset of the same name, and then publishes the release. A newer
   release becomes GitHub's "latest" only if its version is higher (make_latest "legacy").

Environment: CI_COMMIT_TAG, CI_COMMIT_SHA, CI_API_V4_URL, CI_PROJECT_ID (GitLab CI),
PROJECT_ACCESS_TOKEN (scope read_api or api, for the changelog), GITHUB_REPOSITORY (e.g.
EvoAlOSS/evoal-benchmark-suites) and GITHUB_TOKEN (fine-grained token, contents read and write).
No token is printed.

Usage: python3 -I ci/github-release.py <archive>
"""
import json
import os
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

GITHUB_API = "https://api.github.com"
GITHUB_UPLOADS = "https://uploads.github.com"
PROJECT_NAME = "evoal-benchmark-suites"

# the mirror needs one to five minutes, a busy GitLab longer
TAG_TIMEOUT_SECONDS = 20 * 60
TAG_POLL_SECONDS = 30


def environment(name):
    value = os.environ.get(name, "")
    if not value:
        sys.exit(f"{name} is not set")
    return value


def request(method, url, headers, body=None, content_type="application/json", tolerated=(404,)):
    """Sends a request and returns (status, parsed JSON or None). Fails on any status >= 400 that is not
    tolerated (by default 404)."""
    data = None
    if body is not None:
        data = body if isinstance(body, bytes) else json.dumps(body).encode("utf-8")
        headers = dict(headers, **{"Content-Type": content_type})
    call = urllib.request.Request(url, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(call, timeout=120) as response:
            text = response.read().decode("utf-8")
            return response.status, (json.loads(text) if text else None)
    except urllib.error.HTTPError as error:
        message = error.read().decode("utf-8", "replace")[:2000]
        if error.code in tolerated:
            return error.code, {"message": message}
        sys.exit(f"{method} {url} failed with {error.code}: {message}")


def github_headers(token):
    return {"Authorization": f"Bearer {token}",
            "Accept": "application/vnd.github+json",
            "X-GitHub-Api-Version": "2022-11-28",
            "User-Agent": "evoal-release"}


def first_commit(api, project, tag, headers):
    """The first commit of the tag's history, through GitLab's API (the job's clone may be shallow)."""
    ref = urllib.parse.quote(tag, safe="")
    page = 1
    while True:
        url = f"{api}/projects/{project}/repository/commits?ref_name={ref}&per_page=100&page={page}"
        _, commits = request("GET", url, headers)
        if not commits:
            sys.exit(f"GitLab returned no first commit for {tag}")
        for commit in commits:
            if not commit.get("parent_ids"):
                return commit["id"]
        page += 1


def release_notes(tag, commit):
    api = environment("CI_API_V4_URL")
    project = environment("CI_PROJECT_ID")
    headers = {"PRIVATE-TOKEN": environment("PROJECT_ACCESS_TOKEN")}
    version = urllib.parse.quote(tag, safe="")
    # to: the tag's commit (GitLab's default is the head of the default branch)
    url = f"{api}/projects/{project}/repository/changelog?version={version}&to={commit}"
    status, answer = request("GET", url, headers, tolerated=(404, 422))
    if status == 422 and "no previous tag" in answer.get("message", ""):
        # the first release: the changelog starts after the first commit of the history
        start = first_commit(api, project, tag, headers)
        print(f"No previous release tag, the release notes start after {start[:8]}")
        status, answer = request("GET", f"{url}&from={start}", headers)
    if status != 200 or answer is None:
        sys.exit(f"GitLab returned no changelog for {tag}: {answer}")
    gitlab = os.environ.get("CI_SERVER_URL", "https://gitlab.informatik.uni-bremen.de")
    return for_github(answer.get("notes", ""), gitlab)


def for_github(notes, gitlab="https://gitlab.informatik.uni-bremen.de"):
    """Turns the references of GitLab's changelog into plain text that GitHub does not link: links to
    the private GitLab (commits, merge requests, issues) become their text and the short reference,
    other links stay, and "#n" becomes "evoal-benchmark-suites#n"."""
    def reference(target):
        path = target.rsplit("/-/", 1)[-1] if "/-/" in target else target.rsplit("/", 1)[-1]
        kind, _, number = path.partition("/")
        if kind == "commit" or "@" in path:
            sha = number if kind == "commit" else path.split("@", 1)[1]
            return f"({sha[:8]})"
        if kind == "merge_requests" or "!" in path:
            return f"{PROJECT_NAME}!{number or path.split('!', 1)[1]}"
        if kind in ("issues", "work_items"):
            return f"{PROJECT_NAME}#{number}"
        return ""

    def link(match):
        text, target = match.group(1), match.group(2)
        if target.startswith(("http://", "https://")) and not target.startswith(gitlab):
            return match.group(0)
        found = reference(target)
        if text == "merge request":
            return f"merge request {found}" if found else text
        return f"{text} {found}".strip()

    notes = re.sub(r"\[([^\]]*)\]\(([^)\s]+)\)", link, notes)
    return re.sub(r"(?<![\w/!#-])#(\d+)", rf"{PROJECT_NAME}#\1", notes)


def commit_of_tag(repository, tag, headers):
    """The commit a tag on GitHub points to, or None if the tag is not there."""
    status, ref = request("GET", f"{GITHUB_API}/repos/{repository}/git/ref/tags/{tag}", headers)
    if status == 404 or ref is None:
        return None
    target = ref["object"]
    if target["type"] == "tag":
        status, annotated = request("GET", target["url"], headers)
        return annotated["object"]["sha"] if annotated else None
    return target["sha"]


def wait_for_tag(repository, tag, commit, headers):
    deadline = time.monotonic() + TAG_TIMEOUT_SECONDS
    while True:
        found = commit_of_tag(repository, tag, headers)
        if found == commit:
            print(f"The tag {tag} is on GitHub at {commit[:8]}")
            return
        if found is not None:
            sys.exit(f"The tag {tag} on GitHub points to {found[:8]}, not to {commit[:8]}")
        if time.monotonic() > deadline:
            sys.exit(f"The mirror did not push the tag {tag} to GitHub within {TAG_TIMEOUT_SECONDS // 60} "
                     "minutes (see Settings, Repository, Mirroring repositories on GitLab)")
        print(f"Waiting for the mirror to push the tag {tag} to GitHub")
        time.sleep(TAG_POLL_SECONDS)


def release_of_tag(repository, tag, headers):
    """The release of the tag, also a draft (which GET .../releases/tags/<tag> does not find), or None."""
    page = 1
    while True:
        url = f"{GITHUB_API}/repos/{repository}/releases?per_page=100&page={page}"
        _, releases = request("GET", url, headers)
        if not releases:
            return None
        for release in releases:
            if release["tag_name"] == tag:
                return release
        page += 1


def publish(repository, tag, commit, notes, archive, headers):
    releases = f"{GITHUB_API}/repos/{repository}/releases"
    fields = {"name": f"EvoAl Benchmark Suites {tag}", "body": notes}
    release = release_of_tag(repository, tag, headers)
    if release is None:
        draft = dict(fields, tag_name=tag, target_commitish=commit, prerelease="-" in tag, draft=True)
        _, release = request("POST", releases, headers, draft)
        print(f"Created the draft of the release {tag}")
    else:
        _, release = request("PATCH", f"{releases}/{release['id']}", headers, fields)
        print(f"Updated the release {tag}")

    name = os.path.basename(archive)
    for asset in release.get("assets", []):
        if asset["name"] == name:
            request("DELETE", f"{GITHUB_API}/repos/{repository}/releases/assets/{asset['id']}", headers)
            print(f"Removed the old asset {name}")

    with open(archive, "rb") as file:
        content = file.read()
    query = urllib.parse.urlencode({"name": name})
    url = f"{GITHUB_UPLOADS}/repos/{repository}/releases/{release['id']}/assets?{query}"
    _, asset = request("POST", url, headers, content, content_type="application/zip")
    print(f"Uploaded {asset['name']}")

    if release.get("draft"):
        published = {"draft": False, "make_latest": "legacy"}
        _, release = request("PATCH", f"{releases}/{release['id']}", headers, published)
    print(f"Published the release {release['html_url']}")


def main():
    if len(sys.argv) != 2:
        sys.exit("Usage: python3 -I ci/github-release.py <archive>")
    archive = sys.argv[1]
    tag = environment("CI_COMMIT_TAG")
    commit = environment("CI_COMMIT_SHA")
    repository = environment("GITHUB_REPOSITORY")
    headers = github_headers(environment("GITHUB_TOKEN"))

    notes = release_notes(tag, commit)
    wait_for_tag(repository, tag, commit, headers)
    publish(repository, tag, commit, notes, archive, headers)


if __name__ == "__main__":
    main()
