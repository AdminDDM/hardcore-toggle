from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import argparse
import json
import os
import subprocess
import tempfile

root = Path(__file__).resolve().parent
parser = argparse.ArgumentParser()
parser.add_argument("family", choices=["1.13.2", "1.14.4", "1.15.2", "1.16.5"])
pgroup = parser.add_mutually_exclusive_group(required=True)
pgroup.add_argument("--classpath")
pgroup.add_argument("--installer", type=Path)
parser.add_argument("--minecraft-dir", type=Path)
parser.add_argument("--javac", default="javac")
parser.add_argument("--out", type=Path, default=root / "dist")
args = parser.parse_args()
version = args.family
families = {
    "1.13.2": ("[1.13.2]", "[25,26)", "1.13.2", "net.minecraftforge.client.GuiIngameForge", "renderHealth", "(II)V"),
    "1.14.4": ("[1.14.2,1.14.5)", "[26,29)", "1.14.2-1.14.4", "net.minecraftforge.client.ForgeIngameGui", "renderHealth", "(II)V"),
    "1.15.2": ("[1.15,1.15.3)", "[29,32)", "1.15-1.15.2", "net.minecraftforge.client.gui.ForgeIngameGui", "renderHealth", "(II)V"),
    "1.16.5": ("[1.16.1,1.16.6)", "[32,37)", "1.16.1-1.16.5", "net.minecraftforge.client.gui.ForgeIngameGui", "renderHealth", "(IILcom/mojang/blaze3d/matrix/MatrixStack;)V"),
}
game, loader, label, owner, method, descriptor = families[version]
server_data = "net.minecraft.client.multiplayer.ServerData"
values = {
    "LOADER_VERSION": loader,
    "MINECRAFT_VERSION": game,
    "EVENTPACKAGE": "fml.common.gameevent" if version == "1.13.2" else "event",
    "STORAGEIMPORT": "import net.minecraft.world.storage.FolderName;" if version == "1.16.5" else "",
    "WORLDFOLDER": "server.func_240776_a_(FolderName.field_237253_i_).toAbsolutePath().normalize().getFileName()" if version == "1.16.5" else "server.func_71270_I()",
    "SERVERDATACLASS": server_data,
    "PACKFORMAT": "6" if version == "1.16.5" else "5" if version == "1.15.2" else "4",
    "HUDCLASS": owner,
    "HUDMETHOD": method,
    "HUDDESC": descriptor,
}

def render(src):
    for key, value in values.items():
        src = src.replace(key, value)
    return src

def add(out, rel, data):
    from zipfile import ZipInfo
    item = ZipInfo(rel)
    item.compress_type = ZIP_DEFLATED
    out.writestr(item, data)

def installed_classpath(installer, game_dir):
    if game_dir is None:
        parser.error("--installer requires --minecraft-dir pointing to an installed Forge instance")
    game_dir = game_dir.resolve()
    libraries = game_dir / "libraries"
    with ZipFile(installer) as z:
        profile = json.loads(z.read("install_profile.json"))
        forge = json.loads(z.read("version.json"))
    if profile["minecraft"] != version:
        parser.error("installer does not match the selected build family")
    vanilla = json.loads((game_dir / "versions" / version / f"{version}.json").read_text())
    deps = {}

    def path_of(coordinate):
        call, _, ext = coordinate.strip("[]").partition("@")
        group, artifact, release, *rest = call.split(":")
        return libraries.joinpath(*group.split("."), artifact, release,
                                  "-".join((artifact, release, *rest)) + "." + (ext or "jar"))

    for lib in forge["libraries"] + vanilla["libraries"]:
        raw = lib.get("downloads", {}).get("artifact", {}).get("path")
        p = libraries / raw if raw else path_of(lib["name"])
        if p.is_file():
            deps.setdefault(lib["name"].rsplit(":", 1)[0], p)
    extra = [path_of(profile["data"][key]["client"]) for key in ("PATCHED", "MC_SRG")]
    extra += [path_of(profile["path"] + ":universal")]
    absent = [str(x) for x in extra if not x.exists()]
    if absent:
        parser.error("missing Forge libraries: " + ", ".join(absent))
    return os.pathsep.join(map(str, [*deps.values(), *extra]))

classpath = args.classpath or installed_classpath(args.installer, args.minecraft_dir)
args.out.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory() as work:
    src = Path(work) / "src"
    classes = Path(work) / "classes"
    classes.mkdir()
    sources = []
    for path in (root / "src/main/java").rglob("*.java"):
        dest = src / path.relative_to(root / "src/main/java")
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(render(path.read_text()))
        sources.append(str(dest))
    subprocess.run([args.javac, "-source", "8", "-target", "8", "-encoding", "UTF-8", "-proc:none", "-cp", classpath, "-d", str(classes), *sources], check=True)
    target = args.out / f"hardcore-toggle-1.0-mc{label}-forge.jar"
    with ZipFile(target, "w") as out:
        add(out, "META-INF/MANIFEST.MF", b"Manifest-Version: 1.0\r\n\r\n")
        add(out, "LICENSE", (root / "LICENSE").read_bytes())
        resources = root / "src/main/resources"
        for path in sorted(resources.rglob("*")):
            if path.is_file():
                data = render(path.read_text()).encode() if path.suffix in {".js", ".toml", ".mcmeta"} else path.read_bytes()
                add(out, path.relative_to(resources).as_posix(), data)
        for path in sorted(classes.rglob("*.class")):
            add(out, path.relative_to(classes).as_posix(), path.read_bytes())
    print(target)
