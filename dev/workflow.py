"""ParticlePanel local workflow. No network during builds or offline status."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import time
import zipfile

ROOT = Path(__file__).resolve().parents[1]
os.chdir(ROOT)
WORK = ROOT / "test/workflow"
WORK.mkdir(parents=True, exist_ok=True)
GAME = Path("E:/.minecraft/versions/PWT&TACS")
MOD = Path("src/main/resources/fabric.mod.json")
MC = "26.1.2"
VERSION = json.loads(MOD.read_text("utf8"))["version"]
JAR = ROOT / f"dist/particlepanel-{VERSION}+{MC}.jar"
PATTERN = r"\d+\.\d+\.\d+(?:-beta\.[1-9]\d*)?"
REPO = "jiaotianjian67/Particle_Panel"


def require(ok, message):
    if not ok:
        raise ValueError(message)


def git(*args):
    return subprocess.check_output(["git", *args], encoding="utf8").strip()


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(path.suffix + ".tmp")
    tmp.write_text(value if isinstance(value, str) else json.dumps(
        value, ensure_ascii=False, indent=2) + "\n", encoding="utf8", newline="\n")
    tmp.replace(path)


def read(path):
    return json.loads(path.read_text("utf8")) if path.exists() else {}


def source():
    h = hashlib.sha256()
    for p in sorted([Path("build.sh"), Path("LICENSE"), *Path("src").rglob("*")]):
        if p.is_file():
            h.update(f"{p.as_posix()}:{sha(p)}\n".encode())
    return h.hexdigest()


def validate(jar, version):
    with zipfile.ZipFile(jar) as z:
        require(z.testzip() is None and json.loads(z.read("fabric.mod.json"))["version"] == version,
                f"Invalid JAR: {jar}")


def installed(jar):
    jars = list((GAME / "mods").glob("particlepanel-*.jar"))
    return len(jars) == 1 and jars[0].name == jar.name and jar.exists() and sha(jars[0]) == sha(jar)


def deploy(jar, game):
    mods = game / "mods"
    require(mods.is_dir() and not mods.is_symlink(), "Missing or linked mods directory")
    old = list(mods.glob("particlepanel-*.jar"))
    dest = mods / jar.name
    digest = sha(jar)
    if old == [dest] and sha(dest) == digest:
        return
    backup = game / "backups" / f"particlepanel-{time.time_ns()}"
    backup.mkdir(parents=True)
    stage = backup / "new.tmp"
    shutil.copyfile(jar, stage)
    require(sha(stage) == digest, "Staging hash mismatch")
    moved = []
    try:
        for item in old:
            item.rename(backup / item.name)
            moved.append(item)
        stage.rename(dest)
        require(sha(dest) == digest, "Install hash mismatch")
    except Exception:
        if not stage.exists():
            dest.rename(stage)
        for item in moved:
            (backup / item.name).rename(item)
        raise


def run(args, log, cwd=ROOT, timeout=300):
    with log.open("wb") as out:
        result = subprocess.run(args, cwd=cwd, stdout=out, stderr=subprocess.STDOUT,
                                timeout=timeout, env={**os.environ, "PPPACK": "0"})
    require(not result.returncode, f"Exit {result.returncode}: {log}")
    return log.read_text("utf8", errors="replace")


def build():
    # Preserve release artifacts. A clean scratch build is promoted only on success.
    import tempfile
    with tempfile.TemporaryDirectory(dir=WORK) as folder:
        stage = Path(folder)
        for item in ("build.sh", "LICENSE"):
            shutil.copyfile(item, stage / item)
        for item in ("src", "libs"):
            shutil.copytree(item, stage / item)
        run(["C:/Program Files/Git/bin/bash.exe", "./build.sh"], WORK / "build.log", stage)
        jar = stage / "dist" / JAR.name
        validate(jar, VERSION)
        JAR.parent.mkdir(exist_ok=True)
        # Keep the exact published JAR if only ZIP timestamps differ.
        if JAR.exists():
            with zipfile.ZipFile(jar) as a, zipfile.ZipFile(JAR) as b:
                if set(a.namelist()) == set(b.namelist()) and all(
                        a.read(n) == b.read(n) for n in a.namelist()):
                    return
            require("v" + VERSION not in git("tag", "--list").splitlines(),
                    "Tagged build differs. Start the next version before rebuilding.")
        jar.replace(JAR)


def test_game(pack):
    origin = ROOT / ("test-pack" if pack else "test")
    game = WORK / ("bench" if pack else "client")
    game.mkdir(exist_ok=True)
    world = Path("saves/TestWorld")
    if not (game / world).exists():
        shutil.copytree(origin / world, game / world)
    (game / "mods").mkdir(exist_ok=True)
    for p in (origin / "mods").glob("*.jar"):
        if not p.name.startswith("particlepanel-"):
            shutil.copy2(p, game / "mods")
    if pack:
        for name in ("config", "shaderpacks"):
            shutil.copytree(origin / name, game / name, dirs_exist_ok=True)
    options = (origin / "options.txt").read_text("utf8")
    write(game / "options.txt", re.sub(r"(?m)^enableVsync:.*", "enableVsync:false", options))
    return game


def launch(game, mode, log):
    # Use the existing launcher classpath with a dedicated game directory.
    import importlib.util
    pack = mode == "stresseditor"
    os.environ["PPPACK"] = str(int(pack))
    spec = importlib.util.spec_from_file_location("launcher", ROOT / "make_launcher.py")
    launcher = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(launcher)
    args = [launcher.JAVA, f"-Djava.library.path={launcher.NATIVES}",
            "-Dlog4j2.formatMsgNoLookups=true", "-DFabricMcEmu=net.minecraft.client.main.Main",
            "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
            "--sun-misc-unsafe-memory-access=allow", "-Xms512m", "-Xmx4G",
            f"-Dparticlepanel.autotest={mode}", "-Dparticlepanel.autoclose=true"]
    if pack and Path(launcher.AGENT).exists():
        args.append("-javaagent:" + launcher.AGENT)
    if pack:
        sockets = ROOT / "test-pack/socket-tmp"
        sockets.mkdir(exist_ok=True)
        args.append("-Djdk.net.unixdomain.tmpdir=" + str(sockets))
    cp = [launcher.MC_JAR]
    for lib in read(Path(launcher.PROFILE))["libraries"]:
        path = launcher.lib_path(lib["name"])
        if path and Path(path).exists():
            cp.append(path)
    args += ["-cp", ";".join(cp), "net.fabricmc.loader.impl.launch.knot.KnotClient",
             "--username", "Dev", "--version", launcher.VERSION, "--gameDir", str(game),
             "--assetsDir", str(Path(launcher.MC) / "assets"), "--assetIndex", "30",
             "--uuid", "00000000-0000-0000-0000-000000000000", "--accessToken", "0",
             "--userType", "legacy", "--width", "1920" if pack else "1280",
             "--height", "1080" if pack else "800", "--quickPlaySingleplayer", "TestWorld"]
    output = run(args, log, game)
    marker = {"both": "finished, tracked=", "viewport": "viewport test PASSED",
              "stresseditor": "stress PASSED"}[mode]
    require(marker in output and "fw validate -> ok=634 bad=0 total=634" in output
            and not re.search(r"\[AUTOTEST\].*FAIL", output), f"Check {log}")
    return output

def metrics(output, enabled):
    require("seed=734993" in output and "vsync=false editor=true framebuffer=1920x1080" in output,
            "Wrong benchmark profile")
    shader = re.search(r"Using shaderpack: (.+)", output)
    require(bool(shader) == enabled, "Shader mode mismatch")
    window = re.search(r"stress window\(130\.\.250\) (.+)", output)
    require(window, "Missing 45-shot window")
    row = {k: float(v) for k, v in re.findall(r"(\w+)=([\d.]+)", window[1])}
    row["shader"] = shader[1].strip() if shader else "off"
    for name in ("cpu", "gpu"):
        m = re.search(name + r" n=\d+ meanMs=([\d.]+)", output)
        row[name] = float(m[1]) if m else None
    return row


def bench(opt):
    digest = tested()["sha"]
    game = test_game(True)
    jars = [JAR]
    if opt.baseline:
        require(re.fullmatch(PATTERN, opt.baseline) and opt.baseline != VERSION, "Bad baseline")
        jars.insert(0, JAR.with_name(f"particlepanel-{opt.baseline}+{MC}.jar"))
    report = WORK / f"bench-{time.time_ns()}"
    report.mkdir()
    rows = []
    iris = game / "config/iris.properties"
    config = iris.read_text("utf8")
    for enabled in (False, True):
        for i in range(opt.rounds):
            for jar in (jars[::-1] if i % 2 else jars):
                deploy(jar, game)
                write(iris, re.sub(r"(?m)^enableShaders=.*", "enableShaders=" + str(enabled).lower(), config))
                log = report / f"{len(rows)}.log"
                row = metrics(launch(game, "stresseditor", log), enabled)
                row.update(jar=jar.name, sha256=sha(jar), round=i+1)
                rows.append(row)
                write(report / "results.json", rows)
                print(jar.name, row["shader"], i+1, "FPS", row["avgFps"], "p95", row["p95Ms"],
                      "peak", row["peakTracked"], "CPU/GPU ms", row["cpu"], row["gpu"], flush=True)
    require(sha(JAR)==digest, "JAR changed during bench")
    print(report)
    if opt.rounds >= 3:
        write(WORK / "bench-pass.json", {"sha": digest, "baseline": opt.baseline, "report": str(report)})


def api(path, method="GET", **fields):
    args = ["gh", "api", f"repos/{REPO}/{path}", "-X", method]
    if fields:
        args += ["--input", "-"]
    result = subprocess.run(args, input=json.dumps(fields) if fields else None,
                            capture_output=True, encoding="utf8", timeout=90)
    if result.returncode and "gh auth login" in result.stderr and not os.getenv("GH_TOKEN"):
        # Use the same GitHub identity as HTTPS Git, scoped to this process.
        cred = subprocess.run(["git", "credential", "fill"],
            input="protocol=https\nhost=github.com\n\n", text=True, capture_output=True,
            env={**os.environ, "GIT_TERMINAL_PROMPT": "0"}, timeout=20)
        token = re.search(r"(?m)^password=(.+)$", cred.stdout)
        require(token, "Authenticate gh or Git first")
        os.environ["GH_TOKEN"] = token[1]
        return api(path, method, **fields)
    if method == "GET" and "HTTP 404" in result.stderr:
        return None
    require(not result.returncode, result.stderr[:300])
    return json.loads(result.stdout)


def listing(path):
    for page in range(1, 101):
        sep = "&" if "?" in path else "?"
        items = api(f"{path}{sep}per_page=100&page={page}")
        require(isinstance(items, list), "Cannot list " + path)
        yield from items
        if len(items) < 100:
            return
    raise ValueError("Pagination limit")


def next_version():
    if "-beta." in VERSION:
        stem, n = VERSION.rsplit(".", 1)
        return stem + "." + str(int(n)+1)
    prefix, patch = VERSION.rsplit(".", 1)
    return f"{prefix}.{int(patch)+1}-beta.1"


def plan_path(v):
    require(re.fullmatch(PATTERN, v), "Invalid version")
    return WORK / v / "plan.json"


def summary(opt):
    tags = git("tag", "--list", "v*", "--sort=-version:refname").splitlines()
    stable = next((t for t in tags if re.fullmatch(r"v\d+\.\d+\.\d+", t)), "?")
    active = read(plan_path(VERSION))
    progress = read(plan_path(VERSION).with_name("progress.json"))
    report = read(WORK / "tests.json")
    valid = JAR.exists() and report.get("sha") == sha(JAR) and report.get("source") == source() and report.get("runner")==runner()
    branch = git("branch", "--show-current")
    lines = [git("status", "-sb").splitlines()[0] + " " + git("rev-parse", "--short", "HEAD"),
             f"stable(local)={stable} build={VERSION} next={next_version()} "
             f"dirty={len(git('status','--porcelain').splitlines())}",
             f"installed={'MATCH' if installed(JAR) else 'CHECK'} tests={'PASS' if valid else 'unverified'} "
             f"issue={active.get('issue','-')} PR={progress.get('pr','-')}"]
    if active:
        lines.append(f"plan={plan_path(VERSION).relative_to(ROOT)} stage={progress.get('stage',active.get('stage','draft'))}")
    if opt.online:
        remote = api("releases/latest")
        lines.append("GitHub stable=" + remote["tag_name"])
        for ref in {"main", branch, "beta/" + ".".join(VERSION.split(".")[:2])}:
            tip = api("git/ref/heads/" + ref)
            lines.append(ref + "=" + (tip["object"]["sha"][:8] if tip else "local only"))
        for item in listing("issues?state=open"):
            lines.append(f"#{item['number']} {item['title']}")
    lines += re.findall(r"^## 下个版本待办.*", Path("HANDOFF.md").read_text("utf8"), re.M)
    print("\n".join(lines))
    if opt.action == "handoff":
        write(WORK / "handoff.txt", "\n".join(lines)+"\n")


def bilingual(zh, en):
    return zh + "\n\n<details><summary>🌐 English</summary>\n\n" + en + "\n\n</details>"


def start(opt):
    current = plan_path(VERSION)
    continuing = read(current).get("stage")=="develop" and read(current.with_name("progress.json")).get("stage")!="verified"
    v = opt.version or (VERSION if continuing else next_version())
    path = plan_path(v)
    plan = read(path)
    if not plan:
        target = opt.target or "beta/" + ".".join(v.split(".")[:2])
        plan = dict(version=v, base=target, branch="codex/v"+v, title=opt.title or "",
                    scope=["",""], changes=[], validation=["",""], benchmark=False, stage="draft")
        write(path, plan)
    print(path.relative_to(ROOT))
    if not opt.apply:
        return
    require(plan["version"] == v and plan["title"].strip() and all(plan["scope"]), "Fill title and scope")
    require(re.fullmatch(r"beta/\d+\.\d+|main", plan["base"]) and plan["branch"] == "codex/v"+v,
            "Unexpected branch")
    branch, target = plan["branch"], plan["base"]
    tag = "v"+v
    if plan.get("stage") == "develop":
        print("Already started", branch, plan["issue"])
        return
    require(not git("status","--porcelain"), "Commit local changes before start")
    git("fetch","origin",target,"--tags")
    require(not git("tag","--list",tag), "Already tagged")
    title = f"[{tag}] {plan['title']}"
    milestone = next((m for m in listing("milestones?state=all") if m["title"] == tag), None)
    if not milestone:
        milestone = api("milestones","POST",title=tag,description="版本验收 / Version acceptance")
    require(milestone["state"] == "open", "Milestone closed")
    number = milestone["number"]
    issues = [x for x in listing(f"issues?state=all&milestone={number}") if "pull_request" not in x]
    require(len(issues) <= 1, "Ambiguous milestone")
    issue = issues[0] if issues else api("issues","POST", title=title, milestone=number,
        body=bilingual(*["- [ ] "+s for s in plan["scope"]]))
    require(issue["title"] == title and issue["state"] == "open", "Existing issue differs")
    plan.update(issue=issue["number"], milestone=number)
    write(path,plan)
    if git("branch","--show-current") != branch:
        git("switch","--no-track","-c",branch,"origin/"+target)
    require(git("rev-parse","HEAD")==git("rev-parse","origin/"+target), "Unexpected branch base")
    changes = []
    for f, old, new in [(MOD, '"version": "'+VERSION+'"','"version": "'+v+'"'),
                         (Path("build.sh"), 'VERSION="'+VERSION+'+', 'VERSION="'+v+'+')]:
        raw=f.read_bytes()
        require(raw.count(old.encode()) == 1, "Unexpected version field")
        changes.append((f,raw.replace(old.encode(),new.encode())))
    for f,data in changes:
        f.write_bytes(data)
    plan["stage"]="develop"
    write(path,plan)
    print(branch,"issue",plan["issue"])

def runner():
    h = hashlib.sha256()
    for p in [Path(__file__), Path("make_launcher.py"), Path("test/options.txt"),
              *sorted(Path("test/mods").glob("*.jar")), *sorted(Path("libs").glob("*.jar"))]:
        if not p.name.startswith("particlepanel-"):
            h.update((p.name+sha(p)).encode())
    return h.hexdigest()


def tested():
    record = read(WORK / "tests.json")
    validate(JAR, VERSION)
    require(record.get("runner")==runner() and record.get("sha")==sha(JAR) and record.get("source")==source(), "Run check for this source and JAR")
    return record


def prepare(plan):
    require(plan and plan["version"]==VERSION and plan.get("issue") and plan.get("milestone"),
            "Missing active plan. Use start before development")
    changes = plan["changes"]
    require(changes and all(len(pair)==2 and all(s.strip() for s in pair)
                            for pair in changes+[plan["validation"],plan["scope"]]), "Bilingual entries required")
    tag = "v"+VERSION
    title = f"ParticlePanel {tag} (MC {MC})"
    folder = plan_path(VERSION).parent
    blocks, review = [], []
    for i in range(2):
        bullets = "\n".join("- "+pair[i] for pair in changes)
        deps = "[Fabric API](https://github.com/FabricMC/fabric/releases) + [AnotherColorBlock](https://github.com/noone89A/AnotherColorBlock/releases)"
        install = ["安装到同一实例的 mods/，仅保留一个版本。","Place in the same mods/ folder. Keep only one build."][i]
        heading = ["更新与修复","Changes and fixes"][i]
        blocks.append(f"## {heading}\n\n{bullets}\n\nMinecraft {MC} · Java 25 · Fabric · {deps}\n\n"
                      f"{install} \x60{JAR.name}\x60 · SHA256SUMS.txt\n\n#{plan['issue']}")
        review.append(f"{bullets}\n\nboth + viewport · 634/634\n\n{plan['validation'][i]}")
    notes = "\n\n---\n\n".join(blocks)
    body = f"Closes #{plan['issue']}\n\n" + bilingual(*review)
    write(folder/"release.md", notes)
    write(folder/"pr.md", body)
    write(folder/"SHA256SUMS.txt", sha(JAR)+"  "+JAR.name+"\n")
    return tag, title, notes, body


def check_release(tag, title, commit, notes=None):
    ref = api("git/ref/tags/"+tag)
    require(ref and ref["object"]["type"]=="tag", "Missing annotated tag")
    target = api("git/tags/"+ref["object"]["sha"])["object"]["sha"]
    require(target == commit, "Wrong tag target")
    r = api("releases/tags/"+tag)
    require(r and not r["draft"] and r["name"]==title and r["prerelease"]==("-beta." in tag),
            "Release metadata mismatch")
    body = r["body"].replace("\r","").strip()
    require("\n---\n" in body and (notes is None or notes.strip()==body), "Notes mismatch")
    assets = {x["name"]:x for x in r["assets"]}
    require(assets.get(JAR.name,{}).get("digest")=="sha256:"+sha(JAR), "Remote JAR mismatch")
    require("SHA256SUMS.txt" in assets, "Missing checksums")
    data = subprocess.check_output(["gh","api",f"repos/{REPO}/releases/assets/{assets['SHA256SUMS.txt']['id']}",
                                    "-H","Accept: application/octet-stream"]).decode("utf-8-sig")
    require(any(line.split()==[sha(JAR),JAR.name] for line in data.lower().splitlines()), "Checksum mismatch")
    latest = api("releases/latest")
    require((latest["tag_name"]!=tag)==r["prerelease"], "Unexpected Latest status")
    print("Verified", r["html_url"], sha(JAR)[:12])


def publish(plan, opt):
    tag, title, notes, body = prepare(plan)
    record = tested()
    require(installed(JAR), "Install tested JAR first")
    if plan.get("multiplayer"):
        require(read(WORK/"pair-pass.json").get("sha")==record["sha"], "Run check-multi first")
    if plan["benchmark"]:
        result = read(WORK/"bench-pass.json")
        require(result.get("sha")==record["sha"] and result.get("baseline"), "Run bench with -Baseline first")
    branch, target = plan["branch"], plan["base"]
    require(branch=="codex/v"+VERSION and git("branch","--show-current")==branch, "Wrong release branch")
    require(not git("status","--porcelain"), "Commit changes before approval")
    head = git("rev-parse","HEAD")
    stamp = hashlib.sha256((head+record["sha"]+json.dumps(plan,sort_keys=True,
             default=str,ensure_ascii=False)+notes+body).encode()).hexdigest()
    # Checkpoints are separate from the approved release inputs.
    path = plan_path(VERSION).with_name("progress.json")
    progress = read(path)
    print(title, "target", target, "approval", stamp)
    if opt.action=="prepare" or not opt.apply:
        return
    require(opt.approvesha==stamp, "Explicit approval of prepared fingerprint required")
    require(progress.get("head",head)==head, "Release head changed. Review checkpoint")
    require(git("remote","get-url","origin").lower().removesuffix(".git") in
            {"https://github.com/"+REPO.lower(),"https://github.com/jiaotianjian67/particlepanel"},
            "Unexpected origin")
    issue = api(f"issues/{plan['issue']}")
    require(issue["title"]==f"[{tag}] {plan['title']}" and issue["milestone"]["number"]==plan["milestone"],
            "Issue differs from plan")
    pre = "-beta." in tag
    if pre:
        require(target.startswith("beta/"), "Beta must target development branch")
    else:
        require(plan.get("docs_pr") and api(f"pulls/{int(plan['docs_pr'])}")["merged"],
                "Stable release requires merged multilingual documentation PR")
    git("fetch","origin",target,"--tags")
    prs = list(listing(f"pulls?state=all&head={REPO.split('/')[0]}:{branch}&base={target}"))
    require(len(prs)<=1,"Ambiguous PR")
    remote = api("git/ref/heads/"+branch)
    if not prs and (not remote or remote["object"]["sha"]!=head):
        git("push","-u","origin",branch)
    pr = prs[0] if prs else api("pulls","POST",head=branch,base=target,title=issue["title"],body=body)
    require(pr["head"]["sha"]==head and pr["base"]["ref"]==target, "Unexpected PR")
    progress.update(head=head,pr=pr["number"])
    write(path, progress)
    endpoint = f"pulls/{pr['number']}"
    require(pr["title"]==issue["title"], "PR title mismatch")
    if not pr["merged_at"]:
        require(pr["state"]=="open" and not pr["draft"], "PR not ready")
        require(git("merge-base",head,"origin/"+target)==git("rev-parse","origin/"+target),
                "Base advanced. Reconcile and retest before merging")
        if pr["body"]!=body:
            api(endpoint,"PATCH",body=body)
        result=api(endpoint+"/merge","PUT",sha=head,merge_method="merge")
        require(result["merged"],"Merge pending")
    pr = api(endpoint)
    commit = pr["merge_commit_sha"]
    require(pr["merged"] and pr["head"]["sha"]==head, "Merge not confirmed")
    git("fetch","origin",target)
    require(git("rev-parse",commit+"^{tree}")==git("rev-parse",head+"^{tree}"), "Merge differs from tested tree")
    progress["merge"]=commit
    write(path,progress)
    if not git("tag","--list",tag):
        git("tag","-a",tag,commit,"-m",title)
    require(git("cat-file","-t",tag)=="tag" and git("rev-parse",tag+"^{}")==commit, "Tag conflict")
    git("push","origin","refs/tags/"+tag)
    release = next((x for x in listing("releases") if x["tag_name"]==tag),None)
    if not release:
        release=api("releases","POST",tag_name=tag,name=title,body=notes,prerelease=pre,draft=True)
    require(release["name"]==title and release["body"].replace("\r","").strip()==notes.strip()
            and release["prerelease"]==pre,"Existing release differs")
    endpoint=f"releases/{release['id']}"
    if release["draft"]:
        assets={a["name"]:a for a in release["assets"]}
        for file in (JAR,path.with_name("SHA256SUMS.txt")):
            if file.name not in assets:
                subprocess.run(["gh","release","upload",tag,str(file),"-R",REPO],check=True)
        assets={a["name"]:a["digest"] for a in api(endpoint)["assets"]}
        for file in (JAR,path.with_name("SHA256SUMS.txt")):
            require(assets.get(file.name)=="sha256:"+sha(file), "Draft asset mismatch")
        api(endpoint,"PATCH",draft=False,make_latest=str(not pre).lower())
    check_release(tag,title,commit,notes)
    accepted = issue["body"].replace("- [ ] "+plan["scope"][0], "- [x] "+plan["scope"][0]).replace("- [ ] "+plan["scope"][1], "- [x] "+plan["scope"][1])
    if issue["state"]!="closed" or accepted!=issue["body"]:
        api(f"issues/{plan['issue']}","PATCH",body=accepted,state="closed",state_reason="completed")
    milestone=f"milestones/{plan['milestone']}"
    if not list(listing(f"issues?state=open&milestone={plan['milestone']}")):
        api(milestone,"PATCH",state="closed")
    progress["stage"]="verified"
    write(path,progress)
    git("switch",target)
    git("merge","--ff-only","origin/"+target)

def docs():
    files = [*Path(".").glob("README*.md"),Path("HANDOFF.md"),Path("AGENTS.md"),
             *Path("docs/workflow").glob("*.md"),*Path("docs/architecture").glob("*.md"),
             *Path("docs/optimization").glob("*.md"),Path("docs/VERSIONS.md")]
    for category in ("testing","decisions","roadmap"):
        files.extend(Path("docs",category).glob("*.md"))
    for file in files:
        text = file.read_text("utf8")
        for link in re.findall(r"\]\(([^)]+)\)",text):
            if link.startswith(("http:","https:")):
                continue
            path, _, anchor = link.partition("#")
            target = file.parent/path if path else file
            require(target.exists(),f"{file}: {link}")
            if anchor:
                require(f'id="{anchor}"' in target.read_text("utf8"), f"{file}: {link}")
    git("diff","--check")
    git("diff","--cached","--check")
    print("Local links and diff OK",len(files),"files")


def main():
    cli = argparse.ArgumentParser()
    cli.add_argument("action", choices="status handoff start build check install bench prepare publish verify docs check-multi check-server install-server".split())
    for key in ("online","install","apply","refresh"):
        cli.add_argument("--"+key,action="store_true")
    for key in ("version","target","title","baseline","approvesha"):
        cli.add_argument("--"+key)
    cli.add_argument("--rounds",type=int,choices=range(1,11),default=3)
    opt=cli.parse_args()
    action=opt.action
    require(f'VERSION="{VERSION}+{MC}"' in Path("build.sh").read_text("utf8"),"Version mismatch")
    if action in ("status","handoff"):
        summary(opt)
    elif action in ("check-server","check-multi","install-server"):
        tested()
        if action=="install-server":
            require(read(WORK/"pair-pass.json").get("sha")==sha(JAR),"Run check-multi first")
        script="multiplayer.py" if action=="check-multi" else "local_server.py"
        cmd=[sys.executable,"-X","utf8",str(ROOT/"dev"/script)]
        if action=="check-server":
            cmd.append("--check")
        subprocess.run(cmd,check=True)
    elif action=="docs":
        docs()
    elif action=="start":
        start(opt)
    elif action=="bench":
        validate(JAR,VERSION)
        bench(opt)
    elif action in ("prepare","publish"):
        publish(read(plan_path(VERSION)),opt)
    elif action=="verify":
        validate(JAR,VERSION)
        tag="v"+VERSION
        check_release(tag,f"ParticlePanel {tag} (MC {MC})",git("rev-parse",tag+"^{}"))
    else:
        record=WORK/"tests.json"
        if action in ("build","check"):
            before=source()
            build()
            print("Build",JAR.name,sha(JAR)[:12],flush=True)
        if action=="check":
            fingerprint=dict(source=before,sha=sha(JAR),runner=runner())
            if opt.refresh or read(record)!=fingerprint:
                record.unlink(missing_ok=True)
                game=test_game(False)
                deploy(JAR,game)
                for mode in ("both","viewport"):
                    launch(game,mode,WORK/(mode+".log"))
                    print(mode,"PASS 634/634",flush=True)
                require(before==source() and fingerprint["sha"]==sha(JAR),"Build changed during tests")
                write(record,fingerprint)
            else:
                print("Reused both + viewport PASS 634/634")
        if action=="install" or (action=="check" and opt.install):
            tested()
            if read(plan_path(VERSION)).get("multiplayer"):
                require(read(WORK/"pair-pass.json").get("sha")==sha(JAR), "Run check-multi before install")
            deploy(JAR,GAME)
            require(installed(JAR),"Install mismatch")
            print("PWT&TACS verified",sha(JAR))


if __name__=="__main__":
    try:
        main()
    except (OSError,ValueError,subprocess.SubprocessError,zipfile.BadZipFile,KeyError) as exc:
        sys.exit(f"Workflow stopped: {exc}")
