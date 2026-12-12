import argparse
import collections
import json
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import zipfile

BASE = Path(__file__).resolve().parent
JAVA = BASE / "src/main/java"
RESOURCES = BASE / "src/main/resources"
MIXIN = "io/github/rolano/hardcoretoggle/mixin"
PRIMITIVES = {"void": "V", "boolean": "Z", "byte": "B", "char": "C", "short": "S", "int": "I", "long": "J", "float": "F", "double": "D"}
DESCRIPTOR = re.compile(r"L([^;]+);")
LINKED_MEMBERS = {
    "com/mojang/blaze3d/platform/InputConstants": {"UNKNOWN"},
    "com/mojang/blaze3d/platform/InputConstants$Key": {"getValue"},
    "net/minecraft/client/Minecraft": {"gameDirectory", "screen", "player", "level", "getSingleplayerServer", "getCurrentServer"},
    "net/minecraft/client/KeyMapping": {"consumeClick", "isDown"},
    "net/minecraft/client/multiplayer/ServerData": {"ip"},
    "net/minecraft/client/multiplayer/resolver/ServerAddress": {"isValidAddress", "parseString", "getHost", "getPort"},
    "net/minecraft/world/level/storage/LevelResource": {"ROOT"},
    "net/minecraft/world/level/storage/LevelData": {"isHardcore"},
    "net/minecraft/client/server/IntegratedServer": {"getWorldPath"},
    "net/minecraft/server/MinecraftServer": {"getWorldPath"},
}


def command(*args):
    subprocess.run(args, check=True)


def descriptor(t):
    if t.endswith("[]"):
        return "[" + descriptor(t[:-2])
    return PRIMITIVES.get(t, "L" + t.replace(".", "/") + ";")


def mojmap(path):
    names = {}
    members = collections.defaultdict(dict)
    for line in path.read_text().splitlines():
        if line.startswith("#"):
            continue
        if not line.startswith(" ") and " -> " in line and line.endswith(":"):
            canonical, obf = line[:-1].split(" -> ")
            owner = canonical.replace(".", "/")
            names[owner] = obf.replace(".", "/")
        elif line.startswith(" ") and " -> " in line:
            signature, obf = line.strip().rsplit(" -> ", 1)
            signature = re.sub(r"^\d+:\d+:", "", signature)
            vtype, signature = signature.split(" ", 1)
            if "(" in signature:
                name, args = signature.split("(", 1)
                args = args.split(")", 1)[0]
                desc = "(" + "".join(map(descriptor, args.split(",") if args else [])) + ")" + descriptor(vtype)
                if "." in name:
                    continue
                members[owner]["m", name, desc] = obf
            else:
                members[owner]["f", signature, descriptor(vtype)] = obf
    return names, members


def srgmap(path):
    out = collections.defaultdict(dict)
    with zipfile.ZipFile(path) as jar:
        config = json.loads(jar.read("config.json"))
        for line in jar.read(config["data"]["mappings"]).decode().splitlines():
            if line.startswith("tsrg2") or line.startswith("\t\t") or not line:
                continue
            p = line.split()
            if not line.startswith("\t"):
                owner = p[0]
            elif p[1].startswith("("):
                out[owner]["m", p[0], p[1]] = p[2]
            elif len(p) > 2 and (p[1].startswith(("L", "[")) or p[1] in PRIMITIVES.values()):
                out[owner]["f", p[0], p[1]] = p[2]
            else:
                out[owner]["f", p[0], ""] = p[1]
    return out


def tiny(path, names, members, srg, vanilla=False):
    lines = ["tiny\t2\t0\t" + ("obf\tnamed" if vanilla else "named\tsrg")]
    for owner, obf in names.items():
        if not vanilla and owner not in LINKED_MEMBERS:
            continue
        lines.append(f"c\t{obf}\t{owner}" if vanilla else f"c\t{owner}\t{owner}")
        for (kind, name, desc), obf_name in members[owner].items():
            if not vanilla and name not in LINKED_MEMBERS[owner]:
                continue
            obf_desc = DESCRIPTOR.sub(lambda x: "L" + names.get(x[1], x[1]) + ";", desc)
            if vanilla:
                lines.append(f"\t{kind}\t{obf_desc}\t{obf_name}\t{name}")
            else:
                mapped = srg[obf].get((kind, obf_name, obf_desc), srg[obf].get((kind, obf_name, "")))
                if mapped and mapped != name:
                    lines.append(f"\t{kind}\t{desc}\t{name}\t{mapped}")
    path.write_text("\n".join(lines)+"\n")


def minecraft_pack(v):
    major, minor = v.split(".")[1:3] if v.count(".")==2 else (v.split(".")[1], "0")
    major, minor = int(major), int(minor)
    return {17:7, 18:8, 19:9 if minor < 3 else 12 if minor == 3 else 13,
            20:15 if minor <= 1 else 18 if minor == 2 else 22 if minor <= 4 else 32}[major]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--minecraft", required=True)
    parser.add_argument("--forge", required=True)
    parser.add_argument("--client", type=Path, required=True)
    parser.add_argument("--maps", type=Path, required=True)
    parser.add_argument("--mcp", type=Path)
    parser.add_argument("--classpath", required=True)
    parser.add_argument("--tiny-remapper", type=Path, required=True)
    parser.add_argument("--named-client", type=Path)
    parser.add_argument("--java", default="java")
    parser.add_argument("--javac", default="javac")
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--range")
    args = parser.parse_args()
    args.out.parent.mkdir(parents=True, exist_ok=True)
    core = args.forge.split(".")[0]
    v = args.minecraft
    selected_loader = "38" if args.range == "1.18,1.20.4" else core
    release = "16" if v.startswith("1.17.") else "17"
    if int(core) < 50 and args.mcp is None:
        parser.error("--mcp is required through Forge 49")
    names, members = mojmap(args.maps)
    srg = srgmap(args.mcp) if int(core)<50 else {}

    def member(owner, kind, name, descriptor=None):
        if not srg:
            return name
        owner = "net/minecraft/" + owner
        keys = [k for k in members[owner] if k[0] == kind and k[1] == name and (descriptor is None or k[2] == descriptor)]
        if len(keys) != 1:
            raise ValueError((owner, kind, name, keys))
        key, = keys
        desc = DESCRIPTOR.sub(lambda x: "L" + names.get(x[1], x[1]) + ";", key[2])
        obf_name = members[owner][key]
        return srg[names[owner]].get((kind, obf_name, desc), srg[names[owner]].get((kind, obf_name, ""), name))

    def remap(a, b, mapping, src, dest, *cp):
        command(args.java, "-XX:ActiveProcessorCount=2", "-Xmx700M", "-jar", str(args.tiny_remapper), str(a), str(b), str(mapping), src, dest, *map(str, cp))

    with tempfile.TemporaryDirectory() as d:
        stage = Path(d)
        source = stage / "src"
        classes = stage / "classes"
        classes.mkdir()
        shutil.copytree(JAVA, source)
        mixin = source / MIXIN
        p = mixin / "GuiMixin.java"
        a = p.read_text()
        a = a.replace('"renderHearts"', '"' + member("client/gui/Gui", "m", "renderHearts") + '"')
        a = a.replace("LevelData;isHardcore()", "LevelData;" + member("world/level/storage/LevelData", "m", "isHardcore", "()Z") + "()")
        p.write_text(a)
        p = mixin / "MinecraftMixin.java"
        p.write_text(p.read_text().replace('"tick"', '"'+member("client/Minecraft", "m", "tick", "()V")+'"'))
        p = mixin / "OptionsMixin.java"
        p.write_text(p.read_text().replace('"load"', '"' + member("client/Options", "m", "load", "()V") + '"')
                     .replace("keyMappings", member("client/Options", "f", "keyMappings")))
        p = mixin / "ClientLanguageMixin.java"
        p.write_text(re.sub(r"\bstorage\b", member("client/resources/language/ClientLanguage", "f", "storage"), p.read_text()))
        named = args.named_client or stage / "client-named.jar"
        if not args.named_client:
            mapping = stage / "vanilla.tiny"
            tiny(mapping, names, members, srg, vanilla=True)
            remap(args.client, named, mapping, "obf", "named")
        command(args.javac, "-proc:none", "--release", release, "-encoding", "UTF-8", "-classpath",
                f"{named}:{args.classpath}", "-d", str(classes), *[str(p) for p in sorted(source.rglob("*.java"))])
        classjar = stage / "classes.jar"
        with zipfile.ZipFile(classjar, "w", zipfile.ZIP_DEFLATED) as jar:
            for path in sorted(classes.rglob("*.class")):
                jar.write(path, path.relative_to(classes))
        if srg:
            mapping = stage / "forge.tiny"
            tiny(mapping, names, members, srg)
            transformed = stage / "classes-srg.jar"
            remap(classjar, transformed, mapping, "named", "srg", named)
            classjar = transformed
        with zipfile.ZipFile(args.out, "w", zipfile.ZIP_DEFLATED) as jar, zipfile.ZipFile(classjar) as classfiles:
            jar.writestr("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\nMixinConfigs: hardcore_toggle.mixins.json\n\n")
            jar.writestr("META-INF/mods.toml", f'''modLoader="javafml"
loaderVersion="[{selected_loader},)"
license="MIT"
clientSideOnly=true

[[mods]]
modId="hardcore_toggle"
version="1.0"
displayName="Hardcore Toggle"
displayURL="https://github.com/AdminDDM/hardcore-toggle"
logoFile="assets/hardcore_toggle/icon.png"
authors="rolano"
displayTest="IGNORE_ALL_VERSION"
description="Toggle the visual style of your hearts with a keybind."

[[dependencies.hardcore_toggle]]
modId="minecraft"
mandatory=true
versionRange="[{args.range or v}]"
ordering="NONE"
side="CLIENT"
''')
            pack = {"pack_format":minecraft_pack(v), "description":"Hardcore Toggle"}
            if args.range:
                lower, upper = args.range.split(",")
                pack["pack_format"] = minecraft_pack(lower)
                pack["supported_formats"] = [minecraft_pack(lower), minecraft_pack(upper)]
            jar.writestr("pack.mcmeta", json.dumps({"pack": pack}))
            jar.write(BASE/"LICENSE", "LICENSE")
            for path in sorted(RESOURCES.rglob("*")):
                if path.is_file():
                    if path.name == "hardcore_toggle.mixins.json":
                        data = json.loads(path.read_text())
                        data["compatibilityLevel"] = f"JAVA_{release}"
                        jar.writestr(str(path.relative_to(RESOURCES)), json.dumps(data, indent=2))
                    else:
                        jar.write(path, path.relative_to(RESOURCES))
            for info in classfiles.infolist():
                if info.filename.endswith(".class"):
                    jar.writestr(info.filename, classfiles.read(info))


if __name__ == "__main__":
    main()
