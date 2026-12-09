# AGENTS.md — 给接手本项目的 AI

先读 **`HANDOFF.md`**（开发/交接全文）和 **`README.md`**（用户向说明）。本文件只是最短 checklist。

## 项目

- 路径：`D:\AI Agent\FILES\Program\particlepanel`
- 目标：Minecraft **26.1.2** Fabric 模组（ParticlePanel），依赖 [AnotherColorBlock / ParticleEx](https://github.com/noone89A/AnotherColorBlock)。
- 当前版本：**1.6.0**；成品 `dist/particlepanel-1.6.0+26.1.2.jar`（随 GitHub Releases 分发）。
- Git 仓库：已初始化并托管于 `https://github.com/jiaotianjian67/particlepanel`（远程 `origin`，默认分支 `main`）；无 Gradle、无 CI，构建是手写 `javac`。

## 必须遵守

- 只改 `src/`；不要改 `out/`（每次构建重建）或 `dist/` 里的 jar。
- **不要执行 `dev/patches/*.py`**：历史一次性脚本，会改坏源码。
- 改前先在 Git 中提交或切分支做好备份（`.gitignore` 已排除 `out/`、`dist/`、`test/`、`libs/`、`dev/archive/`）；改后必须 `./build.sh`。
- 版本号改两处：`build.sh` 的 `VERSION` + `src/main/resources/fabric.mod.json` 的 `version`。
- 发布前跑 `both` 回归，确认 `[AUTOTEST] fw validate -> ok=634 bad=0 total=634`。

## 最短命令

```bash
cd "/d/AI Agent/FILES/Program/particlepanel"
./build.sh

# 测试（Git Bash）
cp dist/particlepanel-1.6.0+26.1.2.jar test/mods/
rm -f test/mods/particlepanel-1.5.0+26.1.2.jar
python make_launcher.py TestWorld "-Dparticlepanel.autotest=both"
cmd //c test/run.bat
# 看 test/logs/latest.log 的 [AUTOTEST] 行
```

## 关键文档位置

- 环境/架构/数据格式/导出/坑点：`HANDOFF.md`
- 用户玩法/截图：`README.md`
- 历史补丁说明：`dev/README.md`
