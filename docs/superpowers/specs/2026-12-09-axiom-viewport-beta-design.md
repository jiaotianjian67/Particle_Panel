# ParticlePanel 1.7.0-beta.1 设计文档 — Axiom 停靠式 3D 视口工作区

- **分支**：`beta/1.7`
- **目标版本**：`1.7.0-beta.1+26.1.2`（Minecraft 26.1.2 / Fabric Loader >=0.17.0 / AnotherColorBlock）
- **状态**：已确认设计

---

## 1. 改造目标

1. **Axiom 风格停靠式界面（覆盖全部两个界面）**：
   - `FireworkScreen`（烟花秀编辑器）与 `PanelScreen`（粒子面板）从居中遮罩弹窗改为**四周贴边停靠面板 + 顶部工具栏 + 中间 100% 透明实时 3D 游戏世界视口**。
   - 支持单边面板折叠与 `Tab` 键一键隐藏/显示四周 UI。
2. **独立自由编辑器相机**：
   - 通过轻量客户端 `CameraMixin`（`sponge-mixin`）接管 `Camera.alignWithEntity` 尾部，打开编辑器时脱离玩家本体进入自由视角。
   - 仅在鼠标位于中间视口时生效：中键拖动 Orbit 旋转、`Shift`+中键 Pan 平移、滚轮缩放、右键拖动 Look + `WASD/Space/Shift` 自由漫游、`F` 键聚焦选中点。
3. **烟花发射位置 + 爆炸位置 + 小弧度抛物线**：
   - `Shot` 保留 `offX/offY/offZ` 为爆炸位置，新增 `customLaunch`（默认 `false`）与 `launchX/launchY/launchZ` 为发射位置，向后兼容 1.6.0 存档与 `/ppanelplay` 网络协议。
   - 统一采用 `GizmoMath.evalParabola` 二次贝塞尔微拱抛物线（控制点居中且向上抬升 `clamp(horizDist * 0.08, 0.35, 3.5)`），3D 视口轨迹预览与 `ShowRunner` 实际升空火箭共享同一公式。
4. **3D 坐标轴 Gizmo 与建模软件交互**：
   - 通过 `LevelRenderEvents.BEFORE_GIZMOS` + MC 26.1.2 原生 `levelRenderer.collectPerFrameGizmos()` 绘制红 X / 绿 Y / 蓝 Z 箭头、XY / XZ / YZ 平面柄、中心柄与发射点/爆炸点/图层标记（`setAlwaysOnTop()`）。
   - 鼠标射线反投影精确求交拖拽；默认**整体移动**（发射点+爆炸点同步平移），按住 `Alt` 单独移动当前选中点；默认自由平滑，按住 `Ctrl` 吸附到 `0.5` 格；支持 Blender 风格 `G` 抓起 + `X/Y/Z` 锁轴、`Shift+X/Y/Z` 锁平面、`Ctrl+Z/Y` 撤销重做。

---

## 2. 模块划分

- `com.particlepanel.mixin.CameraMixin` + `particlepanel.mixins.json`
- `com.particlepanel.viewport`:
  - `GizmoHandle` / `GizmoMath` / `GizmoRenderer`
  - `EditorCamera` / `ViewportScreen` / `ViewportController`
- `com.particlepanel.panel`: `Shot`、`ShowRunner`、`Runner`
- `com.particlepanel.ui`: `FireworkScreen`、`PanelScreen`
- `com.particlepanel.dev`: `DevAutoTest`（新增 `viewport` 回归模式）
