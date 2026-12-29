import io, json, zipfile, urllib.request, subprocess, glob, os, re
src = open("tools/make_packs.py").read()
ns = {}
exec(src.split("loader = next")[0], ns)   # reuse get() and versions()
get, versions = ns["get"], ns["versions"]

def raw(url):
    req = urllib.request.Request(url, headers={"User-Agent": "terminator-boss-packs"})
    with urllib.request.urlopen(req, timeout=120) as r:
        return r.read()

WANTED = ["fabric-api", "sodium", "sodium-extra", "podium", "lithium", "ferrite-core",
          "immediatelyfast", "entityculling", "moreculling", "dynamic-fps", "modmenu"]
loader = next(v["loader"]["version"] for v in get("https://meta.fabricmc.net/v2/versions/loader/1.21.11") if v["loader"]["stable"])
manifest = get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json")

extra = {
  "animation_settings": {"animation": False, "water": False, "lava": False, "fire": False,
                         "portal": False, "block_animations": False, "sculk_sensor": False},
  "particle_settings": {"particles": False, "rain_splash": False, "block_break": False, "block_breaking": False},
  "detail_settings": {"sky": True, "sun": False, "moon": False, "stars": False,
                      "rain_snow": False, "biome_colors": True, "sky_colors": False},
  "extra_settings": {"show_fps": True},
}
report = []
for mc in ["1.21.11", "26.4.1"]:
    wanted = list(WANTED)
    if not versions("podium", mc):
        wanted.remove("podium")
        if versions("podium-port", mc):
            wanted.append("podium-port")
            report.append(f"{mc} using podium-port")
        else:
            wanted.remove("sodium")
            wanted.remove("sodium-extra")
            report.append(f"{mc} no Podium of any kind: Sodium left out")
    chosen, queue = {}, wanted
    while queue:
        p = queue.pop(0)
        vs = versions(p, mc)
        if not vs:
            report.append(f"{mc} no build: {p}")
            continue
        v = sorted(vs, key=lambda v: (v["version_type"] == "release", v["date_published"]))[-1]
        if v["project_id"] not in chosen:
            chosen[v["project_id"]] = v
            queue += [d["project_id"] for d in v["dependencies"] if d["dependency_type"] == "required" and d["project_id"]]
    files, jars = [], {}
    for v in chosen.values():
        f = next((f for f in v["files"] if f["primary"]), v["files"][0])
        files.append({"path": "mods/" + f["filename"], "hashes": f["hashes"], "downloads": [f["url"]], "fileSize": f["size"]})
        if re.search("sodium|podium", f["filename"], re.I):
            jars[f["filename"]] = raw(f["url"])
    for name, data in jars.items():
        meta = json.loads(zipfile.ZipFile(io.BytesIO(data)).read("fabric.mod.json"), strict=False)
        report.append(f"{mc} {name} depends={meta.get('depends')} breaks={meta.get('breaks')}")
        if "extra" in name.lower():
            open("x.jar", "wb").write(data)
            names = [n[:-6] for n in zipfile.ZipFile("x.jar").namelist() if "SodiumExtraGameOptions" in n]
            out = subprocess.run(["javap", "-p", "-cp", "x.jar", *names], capture_output=True, text=True).stdout
            report += [mc + " " + l.strip() for l in out.splitlines() if l.startswith(("class", "public class", "public static class")) or ("(" not in l and ";" in l)]
            os.remove("x.jar")
    url = next(v["url"] for v in manifest["versions"] if v["id"] == mc)
    client = raw(get(url)["downloads"]["client"]["url"])
    data_version = json.loads(zipfile.ZipFile(io.BytesIO(client)).read("version.json"))["world_version"]
    options = [f"version:{data_version}", "renderDistance:5", "simulationDistance:5", "maxFps:260",
               "enableVsync:false", 'graphicsPreset:"custom"', "ao:false", "biomeBlendRadius:0",
               "particles:2", "entityShadows:false", 'renderClouds:"false"', "mipmapLevels:0",
               "entityDistanceScaling:0.5", "improvedTransparency:false", "cutoutLeaves:false",
               "vignette:false", "menuBackgroundBlurriness:0"]
    index = {"formatVersion": 1, "game": "minecraft", "versionId": "1.0.0", "name": f"Deeiaar Low End {mc}",
             "files": files, "dependencies": {"minecraft": mc, "fabric-loader": loader}}
    with zipfile.ZipFile(f"packs/Deeiaar-LowEnd-{mc}.mrpack", "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("modrinth.index.json", json.dumps(index, indent=2))
        z.writestr("overrides/options.txt", "\n".join(options) + "\n")
        z.writestr("overrides/config/sodium-extra-options.json", json.dumps(extra, indent=2))
        if mc == "1.21.11":
            for jar in glob.glob("build/libs/*.jar"):
                if not jar.endswith("-sources.jar"):
                    z.write(jar, "overrides/mods/" + os.path.basename(jar))
    report.append(f"{mc} mods: " + ", ".join(sorted(f["path"][5:] for f in files)))
open("packs/low-report.txt", "w").write("\n".join(report) + "\n")
