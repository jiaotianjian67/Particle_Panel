# 常见修改指南 · 当前限制 / 已知问题（接手必读） · 已验证记录（截至 2026-12-08）

> 迁自 1.8.1-beta.1 交接资料，保留历史章节号。旧路径、测试数据与手动命令仅供排障。日常操作见[开发流程](../workflow/development.md)。

## 11. 常见修改指南

| 想改什么 | 改哪里 |
| --- | --- |
| 新常规烟花 | `FireworkFamily`（家族）+ `FireworkShapes`（几何）+ `FireworkPreset.buildScene` 分支 + `FireworkRegistry` 注册配色 |
| 新节日 | `Festival` 加定义（22→23 会自动生成 20 个） |
| 调整节日配色/命名 | `FestivalPresets` |
| 新物理参数 | `EffectParams` + `FireworkPreset.buildScene` + `FireworkScreen` 参数行 + `Shot` JSON |
| 新 UI 字段 | `Shot` 加 public 字段 → `FireworkScreen` 的 `drawEditor` 行 + `action`/`startEdit`/`commitEdit` + `Shot.copy/clamp` |
| 新快捷键 | `ShortcutConfig.ACTIONS/LABELS/DEFAULT_*` + `FireworkScreen.keyPressed` |
| 新 Autotest | `DevAutoTest.tick` 的 `MODE.equals` + 一个 `xxxTest` 方法 + 截图/日志 |
| 导出格式 | `CommandExport.Format` + `buildStructure/buildLitematic/buildDatapack` |
| 版本号 | `build.sh` `VERSION` + `fabric.mod.json` `version` + README 历史 + 本文顶部 |

### 加一个常规烟花的模板

1. `FireworkFamily` 加枚举常量（含中文/英文/分类）。
2. `FireworkShapes` 加几何方法，返回单位半径点集 `List<double[]>`。
3. `FireworkPreset.buildScene` 的 `switch (family)` 加 case，用 `burst(...)`/`layer(...)` 生成主层。
4. `FireworkRegistry` 用 `register(new FireworkPreset(family, id, zh, en, ColorMode..., c1, c2))` 注册 2~5 个配色。
5. 跑 `both`，确认 634→新总数、bad=0。

---

## 12. 当前限制 / 已知问题（接手必读）

1. **Litematica 未做真实加载验证**：NBT 结构字段校验过，但没有 Litematica 运行环境；不同投影版本可能不认。优先用原版结构。
2. **文件选择器**：`JFileChooser` 通过 `SwingUtilities.invokeAndWait` 在渲染线程弹窗；全屏下可能出现在窗口后面，也可能短暂卡住渲染。未在真实全屏环境验证。
3. **数据包函数**：导出后必须 `/reload`；多人服务器要手动放 `world/datapacks/`。直接通过自定义 `CommandSourceStack` 调 `function` 在自测里抛过 `UnsupportedOperationException: This function should not run`，但命令方块路径已验证（tracked=280）；正常玩家聊天执行应可用。
4. **旧存档尺寸**：1.5 起新建/AI 镜头默认 3.0；旧存档仍保留旧 scale，需要手动改或重新生成。
5. **性能**：3.0 尺寸 + 45 发 AI 秀粒子量较大；`Runner` 上限会截断。低配机建议降低密度/规模。
6. **文字字体**：依赖本机 AWT 中文字体；缺字体时退化为环。
7. **无自动 CI**：仓库已托管于 GitHub（`origin/main`），但没有配置 GitHub Actions 自动构建；改动前请先提交或切分支，改后本地运行 `./build.sh` 与 `both` 回归。
8. **只支持 26.1.x**：26.2 的粒子/GUI API 可能变。
9. **测试客户端是离线账号**：Realms 401 是正常噪声，不影响单机测试。
10. **README 截图部分为旧版本**（文字/展示图），最终以 `dist/screenshots` 里最新文件为准。
11. **`test/` 是开发环境**：不要把它打包进发布 jar；发布只需要 `src` + `libs` + 构建脚本。
12. **`dev/patches` 不可重复执行**：它们是历史一次性脚本，可能引用已不存在的行；源码为准。

---

## 13. 已验证记录（截至 2026-12-08）

| 项 | 结果 |
| --- | --- |
| `both` 预设校验 | 634/634，bad=0，无 crash（最终包 14:33 复跑） |
| `fwui` UI/AI/节日/导出/引导 | 通过，AI 44–46 发；引导 5 步截图 |
| `fwshow` 8 发样例 | tracked≈8127；截图 |
| `fwphys` 文字烟花 | 噪声/物理正常 |
| `wheeltest` | 参数区 0→84→168 |
| `fwexport` | 数据包 + `/reload` + 结构 + 按钮复刻 tracked=280；剪贴板短指令 32 字符 |
| 安装 | `E:\.minecraft\versions\PWT&TACS\mods` 只保留 `particlepanel-1.6.0+26.1.2.jar` |

最后一次完整构建/安装后，**1.6.0 的 `Shot.copy` 修复**已编译进 jar；如果之后改了任何源码，必须重新跑 `./build.sh` 并重装。
`dist/SHA256SUMS.txt` 是发布时点生成的校验和；重新打包后要同步刷新。

---
