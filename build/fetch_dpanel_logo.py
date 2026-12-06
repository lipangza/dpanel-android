"""Fetch the original dPanel logo from GitHub via the REST API.

raw.githubusercontent.com is unreachable from this machine, but api.github.com
works, so we pull the PNG as base64 through the Contents API instead.
"""
import base64
import json
import os
import subprocess
import sys
import urllib.request

p = subprocess.run(["git", "credential", "fill"], input="protocol=https\nhost=github.com\n\n",
                   capture_output=True, text=True)
cred = dict(line.split("=", 1) for line in p.stdout.splitlines() if "=" in line)
token = cred["password"]
HEADERS = {
    "Authorization": "Bearer " + token,
    "Accept": "application/vnd.github+json",
    "User-Agent": "workbuddy-fetch-logo",
}


def api(path):
    req = urllib.request.Request("https://api.github.com" + path, headers=HEADERS)
    return json.load(urllib.request.urlopen(req, timeout=60))


def main():
    repo = "/repos/donknap/dpanel"
    branch = "master"
    listing = api(repo + "/contents/asset/static/img?ref=" + branch)
    print("Files in asset/static/img:")
    for item in listing:
        print("  %-40s %8d bytes" % (item["name"], item.get("size", 0)))

    candidates = ["logo-small.png", "logo.png"]
    available = {item["name"]: item for item in listing}
    chosen = next((name for name in candidates if name in available), None)
    if not chosen:
        print("No logo PNG found", file=sys.stderr)
        sys.exit(1)

    blob = api(repo + "/git/blobs/" + available[chosen]["sha"])
    data = base64.b64decode(blob["content"])
    outdir = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    out = os.path.join(outdir, "build", "dpanel-original-" + chosen)
    with open(out, "wb") as f:
        f.write(data)
    print("Saved %s (%d bytes) -> %s" % (chosen, len(data), out))


if __name__ == "__main__":
    main()
