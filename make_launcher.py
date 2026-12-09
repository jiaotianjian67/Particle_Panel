#!/usr/bin/env python3
"""Generate a launch script for the ParticlePanel test client (MC 26.1.2 + Fabric)."""
import json
import os
import sys

MC = r"E:\.minecraft"
LIBS = os.path.join(MC, "libraries")
PACK = os.environ.get("PPPACK") == "1"
BASE = os.path.dirname(os.path.abspath(__file__))
GAME = os.path.join(MC, "versions", "PWT&TACS") if PACK else os.path.join(BASE, "test")
PROFILE = os.path.join(MC, "versions", "PWT&TACS", "PWT&TACS.json")
MC_JAR = os.path.join(GAME, "PWT&TACS.jar") if PACK else os.path.join(MC, "versions", "26.1.2", "26.1.2.jar")
NATIVES = os.path.join(GAME, "PWT&TACS-natives") if PACK else os.path.join(MC, "versions", "26.1.2", "26.1.2-natives")
VERSION = "PWT&TACS" if PACK else "PPANEL-TEST"
JAVA = os.path.join(os.environ["APPDATA"], ".minecraft", "runtime", "java-runtime-epsilon", "bin", "java.exe")
AGENT = os.environ.get("PPAGENT", os.path.join(os.path.expanduser("~"), "Desktop", "PCL", "lwjgl-unsafe-agent.jar"))


def lib_path(name):
    parts = name.split(":")
    group, artifact, version = parts[0], parts[1], parts[2]
    classifier = parts[3] if len(parts) > 3 else None
    if "natives-linux" in name or "natives-macos" in name or "natives-osx" in name:
        return None
    if classifier and classifier.startswith(("linux", "osx", "macos")):
        return None
    fname = f"{artifact}-{version}" + (f"-{classifier}" if classifier else "") + ".jar"
    return os.path.join(LIBS, *group.split("."), artifact, version, fname)


def main():
    with open(PROFILE, encoding="utf-8") as f:
        data = json.load(f)
    entries = [MC_JAR]
    for lib in data.get("libraries", []):
        path = lib_path(lib["name"])
        if path and os.path.exists(path):
            entries.append(path)
    cp = ";".join(entries)
    quick_play = sys.argv[1] if len(sys.argv) > 1 else "TestWorld"
    extra = sys.argv[2:] if len(sys.argv) > 2 else []
    width = os.environ.get("PPWIDTH", "1280")
    height = os.environ.get("PPHEIGHT", "800")
    props = " ".join(extra)
    agent = f'-javaagent:"{AGENT}" ' if PACK and os.path.exists(AGENT) else ""
    lines = [
        "@echo off",
        "chcp 65001>nul",
        f'cd /d "{GAME}"',
        f'"{JAVA}" -Djava.library.path="{NATIVES}" '
        f'-Dlog4j2.formatMsgNoLookups=true -DFabricMcEmu=net.minecraft.client.main.Main '
        f'-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 '
        f'--sun-misc-unsafe-memory-access=allow -Xms512m -Xmx4G {agent}{props} '
        f'-cp "{cp}" net.fabricmc.loader.impl.launch.knot.KnotClient '
        f'--username Dev --version {VERSION} --gameDir "{GAME}" '
        f'--assetsDir "{os.path.join(MC, "assets")}" --assetIndex 30 '
        f'--uuid 00000000-0000-0000-0000-000000000000 --accessToken 0 --userType legacy '
        f'--width {width} --height {height} --quickPlaySingleplayer "{quick_play}"',
        "echo EXITCODE=%ERRORLEVEL%",
    ]
    out = os.path.join(BASE, "test-pack" if PACK else "test", "run.bat")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, "w", encoding="utf-8", newline="\r\n") as f:
        f.write("\n".join(lines) + "\n")
    print(out, "written;", len(entries), "classpath entries")


if __name__ == "__main__":
    main()
