"""Prepare a loopback-only Fabric 26.1.2 test server. User supplies eula.txt."""
import hashlib
import subprocess
import sys
import uuid
from workflow import ROOT, WORK, JAR, deploy, write, read, require, validate, VERSION
sys.path.insert(0,str(ROOT))
import make_launcher as launcher
from pathlib import Path
from zipfile import ZipFile
import shutil

MANUAL = WORK / "server"
AUTOMATED = Path(sys.argv[0]).name=="multiplayer.py" or "--check" in sys.argv
SERVER = WORK / "automation-server" if AUTOMATED else MANUAL
PORT = 25792 if AUTOMATED else 25791

def prepare():
    jar = MANUAL / "server.jar"
    require(hashlib.sha1(jar.read_bytes()).hexdigest()=="97ccd4c0ed3f81bbb7bfacddd1090b0c56f9bc51","Wrong Minecraft server")
    require("eula=true" in (MANUAL/"eula.txt").read_text().splitlines(),"Accept EULA in test server first")
    SERVER.mkdir(exist_ok=True)
    if AUTOMATED:
        shutil.copyfile(MANUAL/"eula.txt",SERVER/"eula.txt")
    cp=[]
    with ZipFile(jar) as z:
        for name in z.namelist():
            if name.startswith(("META-INF/versions/","META-INF/libraries/")) and name.endswith(".jar"):
                out=SERVER/"runtime"/name.split("/")[-1]
                out.parent.mkdir(exist_ok=True)
                if not out.exists():
                    out.write_bytes(z.read(name))
                cp.append(str(out))
    for lib in read(Path(launcher.PROFILE))["libraries"]:
        if lib["name"].startswith(("net.fabricmc:","org.ow2.asm:")):
            cp.append(launcher.lib_path(lib["name"]))
    mods=SERVER/"mods"
    mods.mkdir(exist_ok=True)
    for dep in (ROOT/"test/mods").glob("*.jar"):
        if dep.name.startswith(("fabric-api-","AnotherColorBlock-")):
            shutil.copy2(dep,mods/dep.name)
    validate(JAR,VERSION)
    deploy(JAR,SERVER)
    props=SERVER/"server.properties"
    if not props.exists():
        write(props,f"server-ip=127.0.0.1\nserver-port={PORT}\nonline-mode=false\nenforce-secure-profile=false\nview-distance=4\nsimulation-distance=3\nlevel-type=minecraft:normal\ngamemode=creative\nspawn-protection=0\n")
    require("server-ip=127.0.0.1" in props.read_text().splitlines(),"Loopback only")
    if not (SERVER/"ops.json").exists():
        name="PPHost"
        uid=uuid.UUID(bytes=hashlib.md5(("OfflinePlayer:"+name).encode()).digest(),version=3)
        write(SERVER/"ops.json",[dict(name=name,uuid=str(uid),level=4,bypassesPlayerLimit=False)])
    write(SERVER/"classpath.txt",'-cp "'+";".join(cp).replace("\\","/")+'"\n')
    write(SERVER/"start.cmd",'@echo off\ncd /d "%~dp0"\n"'+launcher.JAVA+'" -Xmx2G -Djdk.net.unixdomain.tmpdir=. @classpath.txt net.fabricmc.loader.impl.launch.knot.KnotServer nogui\npause\n')



if __name__=="__main__":
    if "--check" in sys.argv:
        from multiplayer import run
        run(server_only=True)
        sys.exit(0)
    prepare()
    if "--run" in sys.argv:
        sys.exit(subprocess.call([launcher.JAVA,"-Xmx2G","-Djdk.net.unixdomain.tmpdir=.","@classpath.txt","net.fabricmc.loader.impl.launch.knot.KnotServer","nogui"],cwd=SERVER))
