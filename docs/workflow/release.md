# 发布与恢复

1. 用户实测通过后，将本轮变更、验证、已知限制写回[计划](templates.md)，核对版本图、专题和差异，提交本地分支。运行 `./dev/version.ps1 prepare`，检查 plan 同目录的 pr.md、release.md、SHA256SUMS.txt。prepare 与不带 -Apply 的 publish 仅预览，不写 GitHub。
2. 仅用户明确批准本版推送发布后执行 `./dev/version.ps1 publish -Apply -ApproveSha <prepare输出的完整指纹>`。指纹绑定提交、构建、计划和文案，不能替代用户同意。仅授权 push 分支时不要运行完整发布。
3. 脚本推分支、建独立可合并 PR、合并、比对树、推 annotated tag，先建 Release 草稿，核对两份附件摘要后公开，再回读并收尾 Issue、空里程碑与本地分支。断线先 status -Online 并对照 progress.json 和远端编号，仍在同一功能分支且输入未变才重试原命令。冲突或基线变化就停下核对，禁止覆盖标签、强推或重复发版。若只剩本地同步，切回目标后仅快进。
4. `./dev/version.ps1 verify` 独立核验当前版本标签、类型、标题、正文分隔、附件及 Latest。逐项检查正文语义、版本图与实际验收。堆叠 PR、历史补发及系列归档按下列规则单独处理，不套用自动合并。
5. 正式版须单独核对四语文档 PR 的内容和目标，将已合并编号填入 docs_pr。Beta 不覆盖稳定版主页。

   - **每次发布新正式版本**（包括直接从 `beta/1.7` 晋升发布的正式版，即使暂不将代码合入 `main`）都必须通过纯文档 PR 同步更新 `README.md` 及全部多语言 README（`README.en.md`、`README.ja.md`、`README.zh-TW.md`）至最新正式版本（并同步到开发分支，避免冲突；仅 Beta / Pre-release 不覆盖主页稳定版说明）；
   - 系列归档 PR 仅在明确安排归档时创建。每个版本的独立 PR 按上述流程维护。
- **语言与格式规范**：
  - 每个正式版或 Beta 版本各开独立的版本 PR，正文只记录本版本的变更与验证，并用 `Closes #<issue>` 关联对应 Issue。前置版本尚未合入时，后续 PR 可先以该版本分支为基线，待前置 PR 合入后再切回目标开发分支。
  - GitHub **版本 Issue 与 Pull Request 标题**统一写为 **`[v<版本号>] 中文标题`**，例如 `[v1.8.0-beta.2] 优化烟花秀性能与升空尾迹`。代码标识符、分支名与命令可保留英文。
  - **GitHub Release 标题**（name 字段）：正式版、Beta、历史补发一律使用 `ParticlePanel <tag_name> (MC <Minecraft版本>)`。直接使用完整标签名（含一个小写 v），MC 版本取对应构建的游戏版本。使用半角括号和单个半角空格。正式版示例 `ParticlePanel v1.8.0 (MC 26.1.2)`，Beta 示例 `ParticlePanel v1.8.1-beta.1 (MC 26.1.2)`。
  - 标题不加方括号、中点、功能摘要、正式版或补发字样。变化和补发来源写入双语正文，Beta 勾选 Pre-release。发布前按模板生成标题，发布后读取 name 与预期逐字核对。修正标题只更新 name，保留标签、正文、附件、预发布及 Latest 状态。
  - **GitHub Release Notes** 必须采用**上下分块的全中英双语**格式（上半部分完整纯中文 + `---` 分隔线 + 下半部分完整纯英文）；
  - **Issue 正文与评论、Pull Request 正文**采用**「纯中文 + `<details><summary>🌐 English</summary>...</details>` 折叠英文」**双语格式；Milestone 描述为纯文本字段，保持简洁 `中文 / English`。

## 优化记录与发布核验

- 按问题查阅 [优化专题](../optimization/README.md)。仅有实质技术改动时追加对应专题，禁止按版本新建 OPTIMIZATION 报告。渲染写 rendering.md，运动与碰撞写 physics.md，面板与缓存写 ui.md，粒子生成与回收写 particles.md。跨专题只在一处详述，其他位置链接。
- 条目注明版本、问题、机制、取舍、验证与未解决项。原始数据只进 benchmarks.md，标注环境、种子、镜头、光影、垂直同步、粒子峰值、采样窗口、帧时间与局限。缺失数据标明未测，保留不利结果。
- Issue 写需求与验收，PR 写本版实现和验证，Release 面向下载者写可见变化、修复、性能代价、安装与已知限制。三者核对同一版本及关联编号，复用链接，避免复制整篇报告。普通功能只维护 Issue、PR、Release 与版本图。
- 每版合并后逐一核验版本树、合并 SHA、annotated tag、Release 类型、双语正文、JAR 内版本号及 SHA256SUMS.txt。Beta 不设为 Latest。堆叠 PR 也逐版核验，不以最终正式版代替中间预发布。历史补发须标明来源、重建情况及适用范围。
