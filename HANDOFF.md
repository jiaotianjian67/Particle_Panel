# ParticlePanel 交接

Minecraft 26.1.2 Fabric · AnotherColorBlock / ParticleEx。先运行 `./dev/version.ps1 handoff -Online`，离线省略 `-Online`。本地摘要在 `test/workflow/handoff.txt`。版本、分支和安装状态以实时检查为准，历史见[版本图](docs/VERSIONS.md)。

| 任务 | 按需查阅 |
|---|---|
| 立项、构建、同步、发布 | [开发](docs/workflow/development.md) · [测试](docs/workflow/testing.md) · [发布](docs/workflow/release.md) |
| 手动配置、依赖与类职责 | [环境](docs/architecture/environment.md) |
| 播放、数据、AI 编排 | [烟花](docs/architecture/fireworks.md) · [导出](docs/architecture/export.md) |
| 面板和画面 | [交互](docs/architecture/ui.md) · [渲染](docs/optimization/rendering.md) · [玩法和截图](README.md) |
| 已知问题、历史验证 | [维护](docs/architecture/maintenance.md) · [优化专题](docs/optimization/README.md) · [原交接快照](https://github.com/jiaotianjian67/Particle_Panel/blob/a648ec28/HANDOFF.md) |

## 下个版本待办 · 验证火花碰撞框同步

- [ ] **待复现**。已核对 [v1.8.0 的 ParticleLightMixin.java 第 412–421 行](https://github.com/jiaotianjian67/Particle_Panel/blob/v1.8.0/src/main/java/com/particlepanel/mixin/ParticleLightMixin.java#L412-L421) 和 [PR #36 原审查意见](https://github.com/jiaotianjian67/Particle_Panel/pull/36#discussion_r4897500570)。空中快速路径直接更新 `x/y/z`，没有同步碰撞框。接近方块切回 `move()` 时可能回跳或在错误位置碰撞。游戏内现象尚未复现。
- [ ] 固定预设、种子、镜头和方块布局，让同一条火花轨迹先通过空区再靠近方块。分别用 `-Dparticlepanel.optV5B=true` 与 `-Dparticlepanel.optV5B=false` 回放，对照切换前后的位置、碰撞框与首次碰撞点。
- [ ] 仅在复现后修正位置与碰撞框同步，并补充覆盖空中快速路径切回 `move()` 的回归用例。未复现则记录环境及对照结果，保留待查状态。

## 1.9.x

[路线图](docs/roadmap/1.9.x.md) · [决策](docs/decisions/1.9.x.md) · [多人验收](docs/testing/multiplayer.md)。上方碰撞待办归 1.8.1-beta.2 维护线。
