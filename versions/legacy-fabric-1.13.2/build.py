import concurrent.futures
import hashlib
import pathlib
import subprocess
import urllib.request
import zipfile

root = pathlib.Path(__file__).resolve().parent
cache = root / 'build' / 'dependencies'
target = root / 'build'
dist = root / 'dist'
fabric = 'https://maven.fabricmc.net'
legacy = 'https://maven.legacyfabric.net'
target.mkdir(exist_ok=True)
cache.mkdir(exist_ok=True)
dist.mkdir(exist_ok=True)


def fetch(name, url, sha1=None):
    path = cache / name
    if not path.exists():
        with urllib.request.urlopen(url, timeout=60) as response:
            data = response.read()
        if sha1 and hashlib.sha1(data).hexdigest() != sha1:
            raise ValueError(f'Checksum failed: {name}')
        path.write_bytes(data)
    return path


def obtain(spec):
    repo, group, artifact, version, suffix = spec
    name = f'{artifact}-{version}{suffix}.jar'
    return fetch(name, f'{repo}/{group.replace(".", "/")}/{artifact}/{version}/{name}')


def run(*args):
    subprocess.run(args, cwd=root, check=True)


def main():
    specs = [
        (fabric,'net.fabricmc','tiny-remapper','0.11.2',''),
        (fabric,'net.fabricmc','mapping-io','0.7.1',''),
        (fabric,'net.fabricmc','fabric-loader','0.19.3',''),
        (fabric,'net.fabricmc','sponge-mixin','0.17.3+mixin.0.8.7',''),
        (legacy,'net.legacyfabric','intermediary','1.13.2','-v2'),
        (legacy,'net.legacyfabric','yarn','1.13.2+build.604','-v2'),
        *[(fabric,'org.ow2.asm',a,'9.10.1','') for a in ('asm','asm-analysis','asm-commons','asm-tree','asm-util')],
        ('https://libraries.minecraft.net','com.google.guava','guava','21.0',''),
    ]
    with concurrent.futures.ThreadPoolExecutor(8) as pool:
        dependencies = list(pool.map(obtain, specs))
    import json
    manifest = json.loads(fetch('manifest.json', 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json').read_bytes())
    version = next(x for x in manifest['versions'] if x['id'] == '1.13.2')
    metadata = json.loads(fetch('version.json', version['url'], version.get('sha1')).read_bytes())
    download = metadata['downloads']['client']
    client = fetch('client.jar', download['url'], download['sha1'])
    for item, name in [(dependencies[4], 'intermediary.tiny'), (dependencies[5], 'yarn.tiny')]:
        with zipfile.ZipFile(item) as jar:
            (target/name).write_bytes(jar.read('mappings/mappings.tiny'))
    import os
    cp = os.pathsep.join(str(p) for p in dependencies)
    remapper = ['java', '-Xmx512M', '-cp', cp, 'net.fabricmc.tinyremapper.Main']
    remapped = target / 'intermediary.jar'
    named = target / 'named.jar'
    if not named.exists():
        run(*remapper, str(client), str(remapped), str(target/'intermediary.tiny'), 'official', 'intermediary', '--ignoreConflicts')
        run(*remapper, str(remapped), str(named), str(target/'yarn.tiny'), 'intermediary', 'named', '--ignoreConflicts')
    classes = target / 'classes'
    classes.mkdir(exist_ok=True)
    src = root / 'src' / 'main'
    run('javac', '--release', '8', '-proc:none', '-cp', os.pathsep.join((str(named), cp)), '-d', str(classes), *map(str,(src/'java').rglob('*.java')))
    local = target / 'mod-named.jar'
    run('jar', 'cf', str(local), '-C', str(classes), '.', '-C', str(src/'resources'), '.', '-C', str(root), 'LICENSE')
    output = dist / 'hardcore-toggle-1.0-mc1.13.2-legacy-fabric.jar'
    output.unlink(missing_ok=True)
    run(*remapper, str(local), str(output), str(target/'yarn.tiny'), 'named', 'intermediary', str(named), '--ignoreConflicts')


if __name__ == '__main__':
    main()
