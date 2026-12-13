"""One Fabric dedicated server, three real clients. Never targets a public host."""
import re
import subprocess
import time
from contextlib import ExitStack
from pathlib import Path
from local_server import SERVER, PORT, prepare, launcher
from workflow import WORK, ROOT, JAR, deploy, read, require, write, sha
import shutil

def log(name):
    return WORK / (name+".log")

def output(name):
    return log(name).read_text("utf8",errors="replace")

def wait(proc,name,marker,seconds=110):
    until=time.monotonic()+seconds
    while marker not in output(name):
        require(proc.poll() is None and time.monotonic()<until,f"Missing {marker}: {log(name)}")
        time.sleep(0.5)

def client(name):
    folder=WORK/name
    mods=folder/"mods"
    mods.mkdir(exist_ok=True,parents=True)
    for jar in (SERVER/"mods").glob("*.jar"):
        if not jar.name.startswith("particlepanel-"):
            shutil.copyfile(jar,mods/jar.name)
    deploy(JAR,folder)
    options=(ROOT/"test/options.txt").read_text("utf8")
    write(folder/"options.txt",re.sub(r"(?m)^maxFps:.*","maxFps:60",options))
    cp=[launcher.MC_JAR]
    for item in read(Path(launcher.PROFILE))["libraries"]:
        path=launcher.lib_path(item["name"])
        if path and Path(path).is_file():
            cp.append(path)
    return [launcher.JAVA,"-Xmx2G","-Djdk.net.unixdomain.tmpdir=.",f"-Dparticlepanel.loopbackTest={name}",
            "-Djava.library.path="+launcher.NATIVES,"-DFabricMcEmu=net.minecraft.client.main.Main",
            "-Dfile.encoding=UTF-8","-Dstdout.encoding=UTF-8","--sun-misc-unsafe-memory-access=allow",
            "-cp",";".join(cp),"net.fabricmc.loader.impl.launch.knot.KnotClient",
            "--username",name,"--version","PPPAIR","--gameDir",str(folder),
            "--assetsDir",str(Path(launcher.MC)/"assets"),"--assetIndex","30",
            "--uuid","00000000-0000-0000-0000-00000000000"+{"PPHost":"1","PPGuest":"2","PPLate":"3"}[name],
            "--accessToken","0","--userType","legacy","--width","960","--height","540",
            "--quickPlayMultiplayer",f"127.0.0.1:{PORT}"]

def run(server_only=False):
    prepare()
    with ExitStack() as stack:
        def launch(name,args,game):
            out=stack.enter_context(log(name).open("wb"))
            proc=subprocess.Popen(args,cwd=game,stdin=subprocess.PIPE,stdout=out,stderr=subprocess.STDOUT)
            def close():
                if proc.poll() is None:
                    if name=="pair-server":
                        proc.stdin.write(b"stop\n")
                        proc.stdin.flush()
                    else:
                        proc.terminate()
                    try:
                        proc.wait(25)
                    except subprocess.TimeoutExpired:
                        proc.kill()
                        proc.wait()
            stack.callback(close)
            return proc
        server=launch("pair-server",[launcher.JAVA,"-Xmx2G","-Djdk.net.unixdomain.tmpdir=.",
            "-Dstdout.encoding=UTF-8","@classpath.txt","net.fabricmc.loader.impl.launch.knot.KnotServer","nogui"],SERVER)
        wait(server,"pair-server","Done (")
        print("Fabric server ready",flush=True)
        if server_only:
            return
        for name in ("PPGuest","PPHost"):
            proc=launch(name,client(name),WORK/name)
            wait(proc,name,"[PAIR] ready")
            print(name,"ready",flush=True)
        wait(proc,name,"[PAIR] run=2 frame=45",45)
        late=launch("PPLate",client("PPLate"),WORK/"PPLate")
        guest=output("PPGuest")
        host=output("PPHost")
        seeds=lambda log:re.findall(r"\[HOST\] started seed=(-?\d+) shots=(\d+)",log)
        require(seeds(guest)==seeds(host) and [s[1] for s in seeds(host)]==["1","120"],"Seed mismatch")
        states=lambda log:re.findall(r"run=(\d+) frame=45 stars=(\d+) hash=(-?\d+)",log)
        require(len(states(guest))==2 and states(guest)==states(host) and
                all(int(item[1])>0 for item in states(guest)), "Star positions or velocities differ")
        print("Matching star states",states(guest))
        for result in [guest,host]:
            require("[PAIR] stopped 1" in result,"Stop failed")
            require("[FREEZE] hosted=true frozen=true" in result,"Server pause failed")
        require("[FREEZE] hosted=false frozen=true" in guest and "[FREEZE] continued=true" in guest,
                "Local pause/resume failed")
        require("需要管理员播放权限" in guest,"Guest permission check failed")
        wait(server,"pair-server","PPHost left the game",25)
        wait(server,"PPGuest","[PAIR] run=2 frame=190",25)
        require(re.search(r"frame=190 stars=[1-9]",output("PPGuest")),"Missing stars after disconnect")
        require(all(sha(WORK/game/"mods"/JAR.name)==sha(JAR) for game in ("PPHost","PPGuest","PPLate",SERVER.name)),"JAR mismatch")
        wait(late,"PPLate","frame=390",45)
        wait(server,"PPGuest","frame=390",10)
        def snapshot(name):
            return re.search(r"frame=390 stars=([1-9]\d*) hash=(-?\d+)",output(name)).groups()
        require(snapshot("PPGuest")==snapshot("PPLate"), "Late join state mismatch")
        require(seeds(output("PPLate"))==seeds(host)[-1:], "Late join seed mismatch")
        print("Late join matched",snapshot("PPLate"))
        print("PASS guest denied, same seeds, stop, host disconnect",sha(JAR))
        write(WORK/"pair-pass.json",dict(sha=sha(JAR),seeds=seeds(host),states=states(guest)))

if __name__=="__main__":
    run()
