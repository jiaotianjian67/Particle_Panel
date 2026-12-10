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

## 新版本开发与发布流程（必须遵守 · 方案 A：Issue-Driven + PR）

每次用户提出开发新版本（或 Beta 迭代）时，严格按以下顺序推进，**禁止未测试确认就直接 push、合入 PR 或发布 Release**：

1. **立项建 Issue**：先创建对应 GitHub Issue（按对话/迭代拆分，附 checklist 并关联版本 Milestone，如 `v1.7.x`）。
2. **切分支开发与校验**：从目标分支（如 `beta/1.7`）切出特性/修复分支（如 `feat/v1.7.2-...`、`fix/...`）完成开发，运行 `./build.sh` 编译并跑通 `both`（及 `viewport` 等对应专项）回归测试。
3. **先同步本地启动器 + `grill-me`**：将新生成的 `dist/particlepanel-<VERSION>.jar` 同步至用户本地启动器 `E:\.minecraft\versions\PWT&TACS\mods\`（同步前移除旧的 `particlepanel-*.jar` 避免冲突，校验 SHA256 一致），邀请用户进入游戏实测并持续 `grill-me` 迭代；每轮修改后重新 `./build.sh` 并同步启动器，**直到用户明确回复确认 OK**。
4. **确认 OK 后走 PR 合入与发布**：
   - 将特性/修复分支推送到 GitHub，提交 **Pull Request 合回目标分支**（如 `beta/1.7`，正文写明 `Closes #<issue>` 以在合并时自动关闭对应 Issue），合并后按照版本树打 annotated tag 并推送；
   - 创建对应的 GitHub Release / Pre-release（附带 `.jar` 与 `SHA256SUMS.txt`），**每次推送新版本**（含 Beta / Pre-release / 正式版）都必须配上清晰完整的**更新/修复说明**（Release Notes，涵盖新增功能、Bug 修复与视觉/性能改动）；
   - 开发测试期间持续维护长期 **`beta/1.7 -> main` Draft PR** 汇总整个 `1.7.x` 视觉/UI 重制；**每次发布稳定版本**时，将该 Draft PR 转为正式 PR 合入 `main`，并同步更新 `README.md`（含多语言说明）到最新稳定版本（Beta / Pre-release 不覆盖稳定版主页说明）。
- **语言与格式规范**：所有 GitHub **Issue（标题、正文、评论）、Pull Request（标题、正文）与 Milestone 描述**必须统一使用**中文**撰写（代码标识符、分支名、命令与版本号等专有名词可保留英文）；所有 **GitHub Release Notes** 必须采用**全中英双语**格式（与 `v1.6.0` / `v1.7.x` 一致：引言、运行环境、逐节更新/修复条目、校验结果及文件说明均须同时提供完整中文与英文内容）。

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
