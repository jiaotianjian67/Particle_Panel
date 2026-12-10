# AGENTS.md — 给接手本项目的 AI

先读 **`HANDOFF.md`**（开发/交接全文）和 **`README.md`**（用户向说明）。本文件只是最短 checklist。

## 项目

- 路径：`D:\AI Agent\FILES\Program\particlepanel`
- 目标：Minecraft **26.1.2** Fabric 模组（ParticlePanel），依赖 [AnotherColorBlock / ParticleEx](https://github.com/noone89A/AnotherColorBlock)。
- 当前版本：**1.6.0**；成品 `dist/particlepanel-1.6.0+26.1.2.jar`（随 GitHub Releases 分发）。
- **`1.7.x` 版本系列定位**：专注于 **Mod 视觉优化与 UI / 动效重制**（Axiom 风格工作区、主题与字体自定义、平滑抗锯齿圆角、3D 交互预览图库等）。
- Git 仓库：已初始化并托管于 `https://github.com/jiaotianjian67/particlepanel`（远程 `origin`，默认分支 `main`）；无 Gradle、无 CI，构建是手写 `javac`。

## 必须遵守

- 只改 `src/`；不要改 `out/`（每次构建重建）或 `dist/` 里的 jar。
- **不要执行 `dev/patches/*.py`**：历史一次性脚本，会改坏源码。
- 改前先在 Git 中提交或切分支做好备份（`.gitignore` 已排除 `out/`、`dist/`、`test/`、`libs/`、`dev/archive/`）；改后必须 `./build.sh`。
- 版本号改两处：`build.sh` 的 `VERSION` + `src/main/resources/fabric.mod.json` 的 `version`。
- 发布前跑 `both` 回归，确认 `[AUTOTEST] fw validate -> ok=634 bad=0 total=634`。

## 新版本开发与发布流程（必须遵守）

每次用户提出开发新版本（或 Beta 迭代）时，按以下顺序推进，**禁止未测试确认就直接 push 或发布 Release**：

1. **开发与构建校验**：在用户指定的分支/版本基线上完成开发，运行 `./build.sh` 编译并跑通 `both`（及对应专项）回归测试。
2. **先同步本地启动器**：将新生成的 `dist/particlepanel-<VERSION>.jar` 同步至用户本地启动器 `E:\.minecraft\versions\PWT&TACS\mods\`（同步前移除旧的 `particlepanel-*.jar` 避免重复制造 Mod 冲突），校验 SHA256 一致。
3. **`grill-me` 与实测迭代**：邀请用户进入游戏实测并持续开展 `grill-me` / 意见反馈；每轮修改后重新 `./build.sh` 并同步启动器，**直到用户明确回复确认 OK**。
4. **确认后自动推送与发布**：用户确认 OK 后，自动按照要求的版本号、分支与标签树位置（version tree）commit、push 到 GitHub 对应分支与 tag，并创建对应的 GitHub Release / Pre-release（附带 `.jar` 与 `SHA256SUMS.txt`）。
   - **每次推送新版本**（含 Beta / Pre-release / 正式版）都必须为该版本配上清晰完整的**更新/修复说明**（Release Notes，涵盖新增功能、Bug 修复与视觉/性能改动）。
   - **每次发布稳定版本**时，同步更新 `README.md`（及多语言说明）的内容到最新稳定版本（Beta / Pre-release 不覆盖稳定版主页说明）。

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
