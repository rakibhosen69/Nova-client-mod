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
