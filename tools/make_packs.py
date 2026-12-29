import json, sys, glob, zipfile, urllib.request, urllib.parse, urllib.error, os

WANTED = ["fabric-api", "lithium", "ferrite-core", "immediatelyfast", "entityculling",
          "moreculling", "dynamic-fps", "modmenu", "zoomify", "appleskin",
          "lambdynamiclights", "continuity"]

def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "terminator-boss-packs"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.load(r)

def versions(project, mc):
    q = urllib.parse.urlencode({"loaders": '["fabric"]', "game_versions": json.dumps([mc])})
    try:
        return get(f"https://api.modrinth.com/v2/project/{project}/version?{q}")
    except urllib.error.HTTPError as e:
        if e.code == 404:
            return []
        raise

loader = next(v["loader"]["version"] for v in get("https://meta.fabricmc.net/v2/versions/loader/1.21.11") if v["loader"]["stable"])
os.makedirs("packs", exist_ok=True)
report = []
for mc in ["1.21.11", "26.4.1"]:
    chosen, missing, queue = {}, [], list(WANTED)
    while queue:
        p = queue.pop(0)
        vs = versions(p, mc)
        if not vs:
            missing.append(p)
            continue
        v = sorted(vs, key=lambda v: (v["version_type"] == "release", v["date_published"]))[-1]
        if v["project_id"] in chosen:
            continue
        chosen[v["project_id"]] = v
        queue += [d["project_id"] for d in v["dependencies"] if d["dependency_type"] == "required" and d["project_id"]]
    # drop any mod whose required dependency has no build for this version
    changed = True
    while changed:
        changed = False
        for pid, v in list(chosen.items()):
            bad = [d["project_id"] for d in v["dependencies"]
                   if d["dependency_type"] == "required" and d["project_id"] and d["project_id"] not in chosen]
            if bad:
                names = [get(f"https://api.modrinth.com/v2/project/{x}")["title"] for x in bad]
                report.append(f"{mc} dropped {v['files'][0]['filename']}: needs {names}")
                del chosen[pid]
                changed = True
    files = []
    for v in chosen.values():
        f = next((f for f in v["files"] if f["primary"]), v["files"][0])
        files.append({"path": "mods/" + f["filename"], "hashes": f["hashes"],
                      "downloads": [f["url"]], "fileSize": f["size"]})
    index = {"formatVersion": 1, "game": "minecraft", "versionId": "1.0.0",
             "name": f"Deeiaar Client {mc}", "files": files,
             "dependencies": {"minecraft": mc, "fabric-loader": loader}}
    with zipfile.ZipFile(f"packs/Deeiaar-Client-{mc}.mrpack", "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("modrinth.index.json", json.dumps(index, indent=2))
        if mc == "1.21.11":
            for jar in glob.glob("build/libs/*.jar"):
                if not jar.endswith("-sources.jar"):
                    z.write(jar, "overrides/mods/" + os.path.basename(jar))
    report.append(f"{mc} (loader {loader}): " + ", ".join(sorted(f["path"][5:] for f in files)))
    report.append(f"{mc} not available: {missing}")
open("packs/report.txt", "w").write("\n".join(report) + "\n")
