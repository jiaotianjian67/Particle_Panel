"""Offline checks. All GitHub writes and Git operations are simulated."""
import io
from contextlib import redirect_stdout
from pathlib import Path
from tempfile import TemporaryDirectory
from types import SimpleNamespace
import unittest
from unittest.mock import patch

import workflow as w


class Workflow(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.jar = self.root / "particlepanel-test.jar"
        self.jar.write_bytes(b"new")
        ctx = patch.multiple(w, ROOT=self.root, WORK=self.root, JAR=self.jar, VERSION="1.8.1-beta.2")
        ctx.start()
        self.addCleanup(ctx.stop)

    def test_start_preview(self):
        with patch.object(w, "api", side_effect=AssertionError), redirect_stdout(io.StringIO()):
            w.start(SimpleNamespace(version=None, title="测试", target=None, apply=False))
        self.assertEqual(w.read(w.plan_path("1.8.1-beta.3"))["stage"], "draft")

    def test_rollback(self):
        mods = self.root / "mods"
        mods.mkdir()
        old = mods / "particlepanel-old.jar"
        old.write_bytes(b"old")
        with patch.object(w, "sha", side_effect=["new", "new", "bad"]), self.assertRaises(ValueError):
            w.deploy(self.jar, self.root)
        self.assertEqual(list(mods.iterdir()), [old])
        self.assertEqual(old.read_bytes(), b"old")

    def test_profile(self):
        log = ("seed=734993 vsync=false editor=true framebuffer=1920x1080\n"
               "stress window(130..250) avgFps=100.1 peakTracked=32000")
        self.assertEqual(w.metrics(log, False)["avgFps"], 100.1)
        with self.assertRaises(ValueError):
            w.metrics(log, True)

    def test_resume(self):
        branch = "codex/v"+w.VERSION
        plan = dict(branch=branch, version=w.VERSION, base="beta/1.8", issue=1,
                    milestone=3, benchmark=False, scope=["范围","scope"], title="测试",
                    changes=[["修复","fix"]], validation=["通过","pass"])
        issue = dict(title=f"[v{w.VERSION}] 测试", milestone=dict(number=3),
                     body=w.bilingual("- [ ] 范围","- [ ] scope"), state="open")
        prs, releases, uploads = [], [], []
        head = "a"*40

        def git(*args):
            return {"remote":"https://github.com/"+w.REPO, "branch":branch,
                    "rev-parse":head, "merge-base":head, "cat-file":"tag"}.get(args[0], "")

        def api(path, method="GET", **kw):
            if path=="issues/1":
                issue.update(kw)
                return issue
            if path.startswith("git/ref/heads/"):
                return None
            if path.startswith("pulls?"):
                return prs
            if path=="pulls":
                prs.append(dict(number=2, head=dict(sha=head), base=dict(ref=plan["base"]),
                                merged_at=None, draft=False, state="open", title=issue["title"],body=kw["body"]))
                return prs[0]
            if path=="pulls/2/merge":
                prs[0].update(merged=True, merge_commit_sha=head, merged_at="now")
                return prs[0]
            if path=="pulls/2":
                return prs[0]
            if path.startswith("releases?"):
                return releases
            if path=="releases":
                releases.append(dict(kw,id=4,assets=[]))
                return releases[0]
            if path=="releases/4":
                releases[0].update(kw)
                return releases[0]
            if path.startswith("issues?") or path=="milestones/3":
                return []
            self.fail(path)

        def upload(args, **kw):
            file = Path(args[4])
            uploads.append(file.name)
            releases[0]["assets"].append(dict(name=file.name,digest="sha256:"+w.sha(file)))
            if len(uploads)==1:
                raise TimeoutError()

        opt = SimpleNamespace(action="publish",apply=False,approvesha="bad")
        with patch.multiple(w, git=git, api=api, installed=lambda _:True,
                            tested=lambda:dict(sha=w.sha(self.jar)), check_release=lambda *args:None), \
             patch.object(w.subprocess,"run",upload), redirect_stdout(io.StringIO()) as out:
            w.publish(plan,opt)
            stamp = out.getvalue().split()[-1]
            opt.apply=True
            with self.assertRaisesRegex(ValueError,"approval"):
                w.publish(plan,opt)
            self.assertFalse(prs)
            opt.approvesha=stamp
            with self.assertRaises(TimeoutError):
                w.publish(plan,opt)
            self.assertTrue(releases[0]["draft"])
            w.publish(plan,opt)
            self.assertFalse(releases[0]["draft"])
            self.assertEqual(issue["state"],"closed")
            self.assertEqual((len(prs),len(releases)),(1,1))
            self.assertEqual(uploads,[self.jar.name,"SHA256SUMS.txt"])
