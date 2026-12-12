import argparse
import json
import pathlib
import subprocess
import tempfile
import zipfile

root = pathlib.Path(__file__).resolve().parent
parser = argparse.ArgumentParser()
parser.add_argument("family", choices=["26.1", "26.2"])
parser.add_argument("classpath")
parser.add_argument("output", type=pathlib.Path)
parser.add_argument("--javac", default="javac")
args = parser.parse_args()
source = root / "src/main"
old = args.family == "26.1"
mixin = "GuiMixin" if old else "HudMixin"
mc = "[26.1,26.1.3)" if old else "[26.2,26.4.1)"
neo = "[26.1.0.19-beta,26.2)" if old else "[26.2.0.95,26.5)"
file = "hardcore_toggle.mixins.json"
metadata = f'''modLoader="javafml"
loaderVersion="[3,)"
license="MIT"

[[mods]]
modId="hardcore_toggle"
version="1.0"
displayName="Hardcore Toggle"
authors="rolano"
description="Toggle the visual style of your hearts with a keybind."
displayURL="https://github.com/AdminDDM/hardcore-toggle"
logoFile="assets/hardcore_toggle/icon.png"
iconFile="assets/hardcore_toggle/icon.png"

[[mixins]]
config="{file}"

[[dependencies.hardcore_toggle]]
modId="neoforge"
type="required"
versionRange="{neo}"
ordering="NONE"
side="CLIENT"

[[dependencies.hardcore_toggle]]
modId="minecraft"
type="required"
versionRange="{mc}"
ordering="NONE"
side="CLIENT"
'''
config = {"required": True, "package": "io.github.rolano.hardcoretoggle.mixin",
          "compatibilityLevel": "JAVA_25", "client": [mixin], "injectors": {"defaultRequire": 1}}
args.output.parent.mkdir(exist_ok=True, parents=True)
with tempfile.TemporaryDirectory() as classes:
    classes = pathlib.Path(classes)
    java = sorted((source / "java").rglob("*.java")) + [source / "patches" / (mixin+".java")]
    subprocess.run([args.javac, "-proc:none", "--release", "25", "-cp", args.classpath,
                    "-d", str(classes), *map(str, java)], check=True)
    with zipfile.ZipFile(args.output, "w", zipfile.ZIP_DEFLATED) as jar:
        jar.writestr("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\r\n\r\n")
        jar.writestr("META-INF/neoforge.mods.toml", metadata)
        jar.writestr(file, json.dumps(config, indent=2) + "\n")
        jar.writestr("LICENSE", (root / "LICENSE").read_bytes())
        for base in [classes, source / "resources"]:
            for path in sorted(base.rglob("*")):
                if path.is_file():
                    jar.writestr(path.relative_to(base).as_posix(), path.read_bytes())
