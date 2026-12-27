#!/usr/bin/env python3
"""Builds a release: every jar runs on all supported Minecraft versions.

Usage: tools/package-release.py [--no-build]

Builds all modules once per Minecraft version, merges the builds (tools/merge_versions.py, the same file as in the
Turbocharged Terrain Diffusion repository) and fills releases/<bundle version>/26.2-26.3/ with the all-in-one jar and, in
separate-mods/, the Vast Structures and Expeditions jars (TD Core is nested in all of them). releases/ only shows the
current version: any other version folder at its top is moved into "releases/archived releases/". README.md and
CHANGELOG.md are yours to update. Needs Java 25 (JAVA_HOME). Test the result with tools/check-merged-jar.py.
"""
import pathlib, re, shutil, subprocess, sys

from merge_versions import merge_jars

ROOT = pathlib.Path(__file__).resolve().parent.parent
RELEASES = ROOT / "releases"
ARCHIVE = RELEASES / "archived releases"
SUPPORTED = ["26.3", "26.2"]  # newest first
MC = f"{SUPPORTED[-1]}-{SUPPORTED[0]}"


def main():
    if set(sys.argv[1:]) - {"--no-build"}:
        sys.exit(__doc__)
    versions = dict(re.findall(r"^(td_\w+)_version=(\S+)$", (ROOT / "gradle.properties").read_text(), re.M))
    if "--no-build" not in sys.argv:
        for mc in SUPPORTED:
            subprocess.run([str(ROOT / "gradlew"), "build", "-q", f"-Pmc={mc}"], cwd=ROOT, check=True)
    folder = RELEASES / versions["td_bundle"] / MC
    if folder.exists():
        shutil.rmtree(folder)
    (folder / "separate-mods").mkdir(parents=True)
    for module, built_name, target in [
        ("td-bundle", "terrain-diffusion-mods", "Vast Structures + Expeditions"),
        ("td-vast-structures", "td-vast-structures", "separate-mods/td-vast-structures"),
        ("td-expeditions", "td-expeditions", "separate-mods/td-expeditions"),
    ]:
        version = versions[module.replace("-", "_")]
        builds = [ROOT / module / ("build/libs" if mc == "26.3" else f"build/mc{mc}/libs") / f"{built_name}-{version}+{mc}.jar"
                  for mc in SUPPORTED]
        jar = folder / f"{target}-{version}+{MC}.jar"
        merge_jars(jar, builds)
        print(jar.relative_to(ROOT), flush=True)
    for old in sorted(RELEASES.iterdir()):
        if old.is_dir() and old.name not in (versions["td_bundle"], ARCHIVE.name):
            if (ARCHIVE / old.name).exists():
                sys.exit(f"{ARCHIVE / old.name} already exists")
            shutil.move(old, ARCHIVE / old.name)
            print(f"archived {old.name}")


if __name__ == "__main__":
    main()
