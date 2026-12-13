# AGENTS.md — 给接手本项目的 AI

先读 **`HANDOFF.md`**（开发/交接全文）和 **`README.md`**（用户向说明）。本文件只是最短 checklist。

## 项目

- 路径：`D:\AI Agent\FILES\Program\particlepanel`
- 目标：Minecraft **26.1.2** Fabric 模组（ParticlePanel），依赖 [AnotherColorBlock / ParticleEx](https://github.com/noone89A/AnotherColorBlock)。
- 当前最新正式版：**1.8.0**（`dist/particlepanel-1.8.0+26.1.2.jar`，已归档合入 `main` 并随 GitHub Releases 分发）。
- **`1.7.x` 版本系列定位**：专注于 **Mod 视觉优化与 UI / 动效重制**（已完成并合入 `main`）。
- **`1.8.x` 版本系列定位（`beta/1.8`）**：专注于 **真实烟花物理引擎重构、高能全亮夜空渲染、物理参数同步与预览/图库重绘，以及全链路深度性能优化**（`v1.8.0` 已完成并合入 `main`）。
- Git 仓库：已初始化并托管于 `https://github.com/jiaotianjian67/particlepanel`（远程 `origin`，默认分支 `main`）；无 Gradle、无 CI，构建是手写 `javac`。

## 必须遵守

- 只改 `src/`；不要改 `out/`（每次构建重建）或 `dist/` 里的 jar。
- **不要执行 `dev/patches/*.py`**：历史一次性脚本，会改坏源码。
- 改前先在 Git 中提交或切分支做好备份（`.gitignore` 已排除 `out/`、`dist/`、`test/`、`libs/`、`dev/archive/`）；改后必须 `./build.sh`。
- 版本号改两处：`build.sh` 的 `VERSION` + `src/main/resources/fabric.mod.json` 的 `version`。
- 发布前跑 `both` 回归，确认 `[AUTOTEST] fw validate -> ok=634 bad=0 total=634`。

## 新版本开发与发布流程（必须遵守 · 方案 A：Issue-Driven + PR）

每次用户提出开发新版本（或 Beta 迭代）时，严格按以下顺序推进，**禁止未测试确认就直接 push、合入 PR 或发布 Release**：

- **默认顺延版本号规则**：每次对话中若用户未明确指定新的主/次版本号或正式发布，则默认作为当前开发版本的**下一个 Beta 版本**进行迭代。已立项版本内的继续开发、实测反馈与修复仍沿用原版本号（例如当前为 `1.8.0-beta.1`，下次未指定新版本号时默认推进为 `1.8.0-beta.2`）。

1. **立项建 Issue**：先创建对应 GitHub Issue（按对话/迭代拆分，附 checklist 并关联版本 Milestone，如 `v1.7.x`）。
2. **切分支开发与校验**：从目标分支（如 `beta/1.7`）切出特性/修复分支（如 `feat/v1.7.2-...`、`fix/...`）完成开发，运行 `./build.sh` 编译并跑通 `both`（及 `viewport` 等对应专项）回归测试。
3. **先同步本地启动器 + `grill-me`**：将新生成的 `dist/particlepanel-<VERSION>.jar` 同步至用户本地启动器 `E:\.minecraft\versions\PWT&TACS\mods\`（同步前移除旧的 `particlepanel-*.jar` 避免冲突，校验 SHA256 一致），邀请用户进入游戏实测并持续 `grill-me` 迭代；每轮修改后重新 `./build.sh` 并同步启动器，**直到用户明确回复确认 OK**。
4. **确认 OK 后走 PR 合入与发布**：
   - 将特性/修复分支推送到 GitHub，提交 **Pull Request 合回目标分支**（如 `beta/1.7`，正文写明 `Closes #<issue>` 以在合并时自动关闭对应 Issue），合并后按照版本树打 annotated tag 并推送；
   - 创建对应的 GitHub Release / Pre-release（附带 `.jar` 与 `SHA256SUMS.txt`），**每次推送新版本**（含 Beta / Pre-release / 正式版）都必须配上清晰完整的**更新/修复说明**（Release Notes，涵盖新增功能、Bug 修复与视觉/性能改动）；
   - **每次发布新正式版本**（包括直接从 `beta/1.7` 晋升发布的正式版，即使暂不将代码合入 `main`）都必须通过纯文档 PR 同步更新 `README.md` 及全部多语言 README（`README.en.md`、`README.ja.md`、`README.zh-TW.md`）至最新正式版本（并同步到开发分支，避免冲突；仅 Beta / Pre-release 不覆盖主页稳定版说明）；
   - 系列归档 PR 仅在明确安排归档时创建。每个版本的独立 PR 按上述流程维护。
- **语言与格式规范**：
  - 每个正式版或 Beta 版本各开独立的版本 PR，正文只记录本版本的变更与验证，并用 `Closes #<issue>` 关联对应 Issue。前置版本尚未合入时，后续 PR 可先以该版本分支为基线，待前置 PR 合入后再切回目标开发分支。
  - GitHub **版本 Issue 与 Pull Request 标题**统一写为 **`[v<版本号>] 中文标题`**，例如 `[v1.8.0-beta.2] 优化烟花秀性能与升空尾迹`。代码标识符、分支名与命令可保留英文。
  - **GitHub Release 标题**（name 字段）：正式版、Beta、历史补发一律使用 `ParticlePanel <tag_name> (MC <Minecraft版本>)`。直接使用完整标签名（含一个小写 v），MC 版本取对应构建的游戏版本。使用半角括号和单个半角空格。正式版示例 `ParticlePanel v1.8.0 (MC 26.1.2)`，Beta 示例 `ParticlePanel v1.8.1-beta.1 (MC 26.1.2)`。
  - 标题不加方括号、中点、功能摘要、正式版或补发字样。变化和补发来源写入双语正文，Beta 勾选 Pre-release。发布前按模板生成标题，发布后读取 name 与预期逐字核对。修正标题只更新 name，保留标签、正文、附件、预发布及 Latest 状态。
  - **GitHub Release Notes** 必须采用**上下分块的全中英双语**格式（上半部分完整纯中文 + `---` 分隔线 + 下半部分完整纯英文）；
  - **Issue 正文与评论、Pull Request 正文**采用**「纯中文 + `<details><summary>🌐 English</summary>...</details>` 折叠英文」**双语格式；Milestone 描述为纯文本字段，保持简洁 `中文 / English`。

## 低开销交接与复测

- 每轮先运行 `./dev/version.ps1 status`。交接时加 `-Online` 汇总 GitHub 最新发布、未结 PR 和 Issue。核对当前分支、版本和差异，按需阅读 HANDOFF、README 对应章节。只在上下文变化时重读。
- 一次立项、一个分支、一个版本 Issue。先查现有编号，复测沿用原 Issue。开发中在本地记录测试摘要，确认后一次更新 Issue 和独立 PR。发布说明从同一组实测结果整理，按上方双语格式发布。GitHub 写入后用编号和 SHA 核对，重试前先查是否已成功。
- `./dev/version.ps1 check` 自动校验双版本号、构建、部署测试副本、跑 both 与 viewport。加 `-Install` 在成功后备份并同步启动器。专项压测另跑。日志只读摘要，失败再搜索对应日志。工具不执行远端写入。
- 版本谱系见 [版本图](docs/VERSIONS.md)。新版本只补本轮关系。单发预算、全场上限和压测口径以对应版本记录为准。

## 优化记录与发布核验

- 按问题查阅 [优化专题](docs/optimization/README.md)。仅有实质技术改动时追加对应专题，禁止按版本新建 OPTIMIZATION 报告。渲染写 rendering.md，运动与碰撞写 physics.md，面板与缓存写 ui.md，粒子生成与回收写 particles.md。跨专题只在一处详述，其他位置链接。
- 条目注明版本、问题、机制、取舍、验证与未解决项。原始数据只进 benchmarks.md，标注环境、种子、镜头、光影、垂直同步、粒子峰值、采样窗口、帧时间与局限。缺失数据标明未测，保留不利结果。
- Issue 写需求与验收，PR 写本版实现和验证，Release 面向下载者写可见变化、修复、性能代价、安装与已知限制。三者核对同一版本及关联编号，复用链接，避免复制整篇报告。普通功能只维护 Issue、PR、Release 与版本图。
- 每版合并后逐一核验版本树、合并 SHA、annotated tag、Release 类型、双语正文、JAR 内版本号及 SHA256SUMS.txt。Beta 不设为 Latest。堆叠 PR 也逐版核验，不以最终正式版代替中间预发布。历史补发须标明来源、重建情况及适用范围。

## 关键文档位置

- 环境/架构/数据格式/导出/坑点：`HANDOFF.md`
- 用户玩法/截图：`README.md`
- 历史补丁说明：`dev/README.md`
