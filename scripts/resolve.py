"""Usage: python3 scripts/resolve.py 1.21.4  -> fills gradle.properties with the right Yarn / Loader / Fabric API."""
import json, re, sys, urllib.parse, urllib.request

mc = sys.argv[1]


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "novaclient-build"})
    return json.load(urllib.request.urlopen(req, timeout=60))


yarn = get(f"https://meta.fabricmc.net/v2/versions/yarn/{mc}")[0]["version"]
loader = next(x["version"] for x in get("https://meta.fabricmc.net/v2/versions/loader") if x["stable"])
q = urllib.parse.urlencode({"game_versions": json.dumps([mc]), "loaders": json.dumps(["fabric"])})
api = get(f"https://api.modrinth.com/v2/project/fabric-api/version?{q}")[0]["version_number"]
patch = int(mc.split(".")[2]) if mc.count(".") == 2 else 0
compat = "modern" if patch >= 9 else "legacy"

props = open("gradle.properties").read()
for k, v in (("minecraft_version", mc), ("yarn_mappings", yarn), ("loader_version", loader),
             ("fabric_version", api), ("compat", compat)):
    props = re.sub(rf"^{k}=.*$", f"{k}={v}", props, flags=re.M)
open("gradle.properties", "w").write(props)
print(mc, yarn, loader, api, compat)

# 1.21.9+ moved SkinTextures and renamed the player skin method
if compat == "modern":
    import pathlib
    for f in pathlib.Path("src").rglob("*.java"):
        s = f.read_text(encoding="utf-8")
        s = s.replace("net.minecraft.client.util.SkinTextures", "net.minecraft.entity.player.SkinTextures")
        s = s.replace('method = "getSkinTextures"', 'method = "getSkin"')
        f.write_text(s, encoding="utf-8")

# 1.21.11 needs a newer Loom
if mc == "1.21.11":
    g = open("build.gradle").read().replace("1.11-SNAPSHOT", "1.14-SNAPSHOT")
    open("build.gradle", "w").write(g)

# 1.21.9+ made world.isClient private
if compat == "modern":
    p = pathlib.Path("src/main/java/dev/nova/client/NovaClient.java")
    p.write_text(p.read_text(encoding="utf-8").replace("world.isClient &&", "world.isClient() &&"), encoding="utf-8")

# 1.21.11 renamed the button click sound method
if mc == "1.21.11":
    p = pathlib.Path("src/main/java/dev/nova/client/NovaScreen.java")
    p.write_text(p.read_text(encoding="utf-8").replace("PositionedSoundInstance.master(", "PositionedSoundInstance.ui("), encoding="utf-8")
