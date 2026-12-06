#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Push the DroidDocker / dPanel-Android project to GitHub via the REST API.

Uses the credential already stored in Git Credential Manager for github.com.
No token is printed or written to disk.
"""
import base64
import json
import os
import subprocess
import sys
import urllib.error
import urllib.request

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
API = "https://api.github.com"

# Files that make up the deliverable project (no build intermediates, no private keystore).
FILES = [
    "README.md",
    "build.sh",
    "docs/screenshot.png",
    "docs/dpanel-logo-original.png",
    "app/src/main/AndroidManifest.xml",
    "app/src/main/java/com/workbuddy/droiddocker/MainActivity.java",
    "app/src/main/res/values/strings.xml",
    "app/src/main/res/drawable/ic_launcher.png",
    "app/src/main/res/drawable/ic_dpanel_logo.png",
    ".gitignore",
    "build/fetch_dpanel_logo.py",
    "build/make_icon.py",
    "build/github_push.py",
    "build/verify_github.py",
    "output/dPanel-Android-v1.5.apk",
]


def credential():
    p = subprocess.run(
        ["git", "credential", "fill"],
        input="protocol=https\nhost=github.com\n\n",
        capture_output=True, text=True,
    )
    if p.returncode != 0:
        raise RuntimeError("git credential fill failed: " + p.stderr.strip())
    out = {}
    for line in p.stdout.splitlines():
        if "=" in line:
            k, v = line.split("=", 1)
            out[k] = v
    if not out.get("username") or not out.get("password"):
        raise RuntimeError("No GitHub credential found in Git Credential Manager")
    return out["username"], out["password"]


def api(method, path, token, payload=None):
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    req = urllib.request.Request(
        API + path, data=data, method=method,
        headers={
            "Accept": "application/vnd.github+json",
            "Authorization": "Bearer " + token,
            "User-Agent": "workbuddy-github-push",
            "X-GitHub-Api-Version": "2022-11-28",
            "Content-Type": "application/json",
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            body = r.read().decode("utf-8")
            return r.status, json.loads(body) if body else {}
    except urllib.error.HTTPError as e:
        body = e.read().decode("utf-8", "replace")
        raise RuntimeError("GitHub API %s %s -> HTTP %d: %s" % (method, path, e.code, body[:400]))


def main():
    user, token = credential()
    status, me = api("GET", "/user", token)
    login = me.get("login")
    print("Authenticated GitHub user: %s" % login)

    repo_name = sys.argv[1] if len(sys.argv) > 1 else "dpanel-android"
    private = "--private" in sys.argv

    try:
        _, repo = api("GET", "/repos/%s/%s" % (login, repo_name), token)
        print("Repository exists: %s" % repo["html_url"])
    except RuntimeError:
        payload = {
            "name": repo_name,
            "description": "dPanel Android - native Android manager for the local Docker daemon on rooted phones",
            "private": private,
            "has_issues": True,
            "has_wiki": False,
        }
        _, repo = api("POST", "/user/repos", token, payload)
        print("Repository created: %s" % repo["html_url"])

    default_branch = repo.get("default_branch") or "main"
    branch = sys.argv[2] if len(sys.argv) > 2 and not sys.argv[2].startswith("--") else default_branch

    # Get current commit SHA (if any) so we can attach a parent.
    parents = []
    try:
        _, ref = api("GET", "/repos/%s/%s/git/ref/heads/%s" % (login, repo_name, branch), token)
        parents = [ref["object"]["sha"]]
        _, base_commit = api("GET", "/repos/%s/%s/git/commits/%s" % (login, repo_name, parents[0]), token)
        _, base_tree = api("GET", "/repos/%s/%s/git/trees/%s" % (login, repo_name, base_commit["tree"]["sha"]), token)
    except RuntimeError:
        # A brand-new repository has no refs and the Git Data API rejects blobs
        # until the first commit exists. Bootstrap it via the Contents API.
        init_rel = ".gitignore"
        with open(os.path.join(BASE, init_rel), "rb") as f:
            init_content = base64.b64encode(f.read()).decode("ascii")
        api("PUT", "/repos/%s/%s/contents/%s" % (login, repo_name, init_rel), token, {
            "message": "chore: initialize repository",
            "content": init_content,
        })
        _, ref = api("GET", "/repos/%s/%s/git/ref/heads/%s" % (login, repo_name, branch), token)
        parents = [ref["object"]["sha"]]
        _, base_commit = api("GET", "/repos/%s/%s/git/commits/%s" % (login, repo_name, parents[0]), token)
        _, base_tree = api("GET", "/repos/%s/%s/git/trees/%s" % (login, repo_name, base_commit["tree"]["sha"]), token)

    tree_entries = []
    for rel in FILES:
        path = os.path.join(BASE, rel.replace("/", os.sep))
        with open(path, "rb") as f:
            content = f.read()
        _, blob = api("POST", "/repos/%s/%s/git/blobs" % (login, repo_name), token, {
            "content": base64.b64encode(content).decode("ascii"),
            "encoding": "base64",
        })
        tree_entries.append({
            "path": rel,
            "mode": "100644",
            "type": "blob",
            "sha": blob["sha"],
        })
        print("  staged %-60s %8d bytes" % (rel, len(content)))

    _, tree = api("POST", "/repos/%s/%s/git/trees" % (login, repo_name), token, {
        "base_tree": base_tree["sha"] if base_tree.get("sha") else None,
        "tree": tree_entries,
    })
    _, commit = api("POST", "/repos/%s/%s/git/commits" % (login, repo_name), token, {
        "message": os.environ.get("COMMIT_MSG", "dPanel Android v1.4: native local Docker manager"),
        "tree": tree["sha"],
        "parents": parents,
    })

    if parents:
        api("PATCH", "/repos/%s/%s/git/refs/heads/%s" % (login, repo_name, branch), token, {
            "sha": commit["sha"], "force": False,
        })
    else:
        api("POST", "/repos/%s/%s/git/refs" % (login, repo_name), token, {
            "ref": "refs/heads/" + branch, "sha": commit["sha"],
        })

    print("\nPushed commit %s to %s:%s" % (commit["sha"][:12], repo["full_name"], branch))
    print("URL: %s" % repo["html_url"])
    print("Raw: %s" % ("https://raw.githubusercontent.com/%s/%s/%s/app/src/main/java/com/workbuddy/droiddocker/MainActivity.java" % (login, repo_name, branch)))


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print("ERROR: %s" % exc, file=sys.stderr)
        sys.exit(1)
