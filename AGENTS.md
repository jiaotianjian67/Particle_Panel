# ParticlePanel · Minecraft 26.1.2 Fabric

- 每轮先 `./dev/version.ps1 status`，交接用 `handoff -Online`。先看 [HANDOFF](HANDOFF.md) 索引与 [README](README.md) 相关段落，按任务选读，未变不重读。只看摘要，失败再查日志。
- 纯文档用 `docs`，流程工具另跑单测，不开模组版本。改前切分支或提交备份。模组只改 src，版本同步 build.sh 和 fabric.mod.json。禁止执行 dev/patches/*.py、手改 out 或 dist。
- [开发](docs/workflow/development.md) · 新迭代默认下一 Beta，当前版本反馈沿用原号。先建关联里程碑的 Issue，再从目标分支开发。一版一计划、一 Issue、一分支、一 PR。补[版本图](docs/VERSIONS.md)，实质优化按[专题](docs/optimization/README.md)记录，禁止按版本另建 OPTIMIZATION。
- [验证](docs/workflow/testing.md) · 每轮模组改后 `check -Install`，必须 build.sh、both 634/634、viewport、相关专项、备份同步 PWT&TACS 并核对 SHA256。用 grill-me 邀请用户实测，修复后重复。性能改动须同场对照。
- [发布](docs/workflow/release.md) · 复用[双语计划](docs/workflow/templates.md)。用户实测明确确认前禁止 push、合并或发布。prepare 后仅按授权范围操作，发布逐版 verify。Issue / PR 标题 `[v<版本号>] 中文标题`，Release 严格为 `ParticlePanel <tag_name> (MC <Minecraft版本>)`。Beta 仅预发布，正式版独立四语 README PR，系列归档需明确安排。

- 1.9.x 按[路线图](docs/roadmap/1.9.x.md)选读并更新进度，执行[分版多人验收](docs/testing/multiplayer.md)。
