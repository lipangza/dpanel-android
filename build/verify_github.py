import base64
import json
import subprocess
import urllib.request

p = subprocess.run(["git", "credential", "fill"], input="protocol=https\nhost=github.com\n\n",
                   capture_output=True, text=True)
cred = dict(line.split("=", 1) for line in p.stdout.splitlines() if "=" in line)
token = cred["password"]

base = "https://api.github.com/repos/lipangza/dpanel-android"


def get(path):
    req = urllib.request.Request(base + path, headers={
        "Authorization": "Bearer " + token,
        "Accept": "application/vnd.github+json",
        "User-Agent": "workbuddy-verify",
    })
    return json.load(urllib.request.urlopen(req, timeout=30))


repo = get("")
print("repo=%s private=%s default_branch=%s size=%dKB" % (
    repo["full_name"], repo["private"], repo["default_branch"], repo["size"]))
tree = get("/git/trees/main?recursive=1")
for e in tree["tree"]:
    if e["type"] == "blob":
        print("  %-62s %8d" % (e["path"], e.get("size", 0)))
commits = get("/commits?per_page=5")
print("commits=%d latest=%s" % (len(commits), commits[0]["sha"][:12]))
apk = get("/contents/output/dPanel-Android-v1.4.apk")
print("apk sha=%s size=%d download_url=%s" % (
    apk["sha"][:12], apk["size"], apk["download_url"]))
