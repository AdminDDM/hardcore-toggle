import argparse
import json

import pathlib
import shutil
import subprocess
import tempfile
import zipfile

root = pathlib.Path(__file__).resolve().parent
parser = argparse.ArgumentParser()
parser.add_argument("family", choices=["1.20.2-1.20.4", "1.20.5-1.21.8", "1.21.9-1.21.11"])
parser.add_argument("--classpath", required=True)
parser.add_argument("--javac", default="javac")
parser.add_argument("--output", type=pathlib.Path, required=True)
args = parser.parse_args()
low, high = args.family.split("-")
high = ".".join(high.split(".")[:-1] + [str(int(high.split(".")[-1]) + 1)])
early = args.family == "1.20.2-1.20.4"
new_keys = args.family == "1.21.9-1.21.11"
java = "17" if early else "21"
with tempfile.TemporaryDirectory() as work:
    work = pathlib.Path(work)
    code = work / "java"
    classes = work / "classes"
    resources = root / "src/main"
    shutil.copytree(resources / "java", code)
    target = code / "io/github/rolano/hardcoretoggle/HardcoreToggle.java"
    target.write_text(target.read_text().replace("KEY_CATEGORY", "KeyMapping.Category.MISC" if new_keys else '"key.categories.misc"'))
    target = code / "io/github/rolano/hardcoretoggle/mixin/OptionsMixin.java"
    target.write_text(target.read_text().replace('{"load()V", "load(Z)V"}', '"load()V"' if new_keys else '{"load()V", "load(Z)V"}'))
    subprocess.run([args.javac, "-proc:none", "--release", java, "-encoding", "UTF-8", "-classpath", args.classpath,
                    "-d", str(classes), *[str(p) for p in code.rglob("*.java")]], check=True)
    metadata = f'''modLoader="javafml"
loaderVersion="[1,)"
license="MIT"

[[mods]]
modId="hardcore_toggle"
version="1.0"
displayName="Hardcore Toggle"
logoFile="assets/hardcore_toggle/icon.png"
authors="rolano"
description="Toggle the visual style of your hearts with a keybind."
displayTest="IGNORE_SERVER_VERSION"

[[dependencies.hardcore_toggle]]
modId="minecraft"
mandatory=true
type="required"
versionRange="[{low},{high})"
ordering="NONE"
side="BOTH"
'''

    metadata += '\n[[mixins]]\nconfig="hardcore-toggle.mixins.json"\n'
    mixins = dict(required=True, minVersion="0.8", package="io.github.rolano.hardcoretoggle.mixin",
                  compatibilityLevel="JAVA_"+java, client=["GuiMixin","OptionsMixin","MinecraftMixin"],
                  injectors=dict(defaultRequire=1))
    args.output.parent.mkdir(exist_ok=True, parents=True)
    with zipfile.ZipFile(args.output, 'w', compression=zipfile.ZIP_DEFLATED) as out:
        out.writestr("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\r\n" + ("MixinConfigs: hardcore-toggle.mixins.json\r\n" if early else "") + "\r\n")
        out.writestr("META-INF/mods.toml" if early else "META-INF/neoforge.mods.toml", metadata)
        out.writestr("hardcore-toggle.mixins.json", json.dumps(mixins, indent=2))
        out.writestr("LICENSE", (root / "LICENSE").read_text())
        for base in [classes, resources]:
            for f in sorted(base.rglob("*")):
                if f.is_file() and (base != resources or f.relative_to(base).parts[0] == "assets"):
                    out.write(f, f.relative_to(base))
