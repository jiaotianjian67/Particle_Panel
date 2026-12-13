# 架构与数据流 · 数据模型与持久化 · AI 编排

> 迁自 1.8.1-beta.1 交接资料，保留历史章节号。旧路径、测试数据与手动命令仅供排障。日常操作见[开发流程](../workflow/development.md)。

## 6. 架构与数据流

### 6.1 两端入口

```
ParticlePanelMain (common/server + client)
 ├─ PayloadTypeRegistry.clientboundPlay().registerLarge(ShowPayload.TYPE, CODEC, 4_000_000)
 └─ /ppanelplay <base64>  (permission >= GAMEMASTERS/level 2)
        ├─ ShowCodec.decode(base64) -> Show
        └─ 对每个玩家 ServerPlayNetworking.send(ShowPayload(json, x, y+1, z))

ParticlePanelClient
 ├─ P 键 / /ppanel -> PanelScreen
 ├─ /fireworks -> FireworkScreen
 ├─ ShowPayload receiver -> ShowRunner.playAt(show, client, origin)
 ├─ 首次进入提示（不自动弹文字教程；烟花秀内自动开始交互引导）
 └─ ClientTickEvents -> Runner/ShowRunner/DevAutoTest 驱动
```

`ShowPayload` 的 JSON 是 `ShowCodec.compact(show)`；坐标是服务端命令方块/玩家位置。

### 6.2 渲染/GUI 事实

- 26.1 的 Screen 是**立即模式 + `extractRenderState`**；本项目的 `FireworkScreen` 自己维护 `hots`（可点击区域）列表，每帧绘制时重建。
- 没有原版 `Button`/`EditBox` 控件；文本输入、滚动条、对话框都是自绘 + 自处理事件。
- 屏幕切换要延迟到当前帧结束（`client.execute`/deferred），不要在绘制中直接 `setScreen`。
- 滚轮/拖动/键盘都在 `FireworkScreen` 内处理；参数区/库/时间线各自带滚动条。
- AWT 字体用于文字烟花栅格化；没有中文字体时退化为环（日志提示）。

### 6.3 烟花播放

`ShowRunner.playAt`：

1. 从 `Shot` 计算原点（`OriginMode`：PLAYER/CROSSHAIR/MANUAL/FEET）。
2. `launch=true` 时先做 26 tick 三段加速火箭 + 尾焰；到点后调用 `preset.buildScene(...)` 生成 burst。
3. 每个场景由 `Runner` 通过 `ParticleUtil.spawnParticle` 生成，表达式字符串来自 `FireworkExpr`。
4. 结束自动 `ShowStore.stash(show)`；循环时重播。

`Runner` 上限（防止卡死）：

| 项 | 值 |
| --- | --- |
| `MAX_TRACKED` | 45000 |
| `MAX_PER_TICK` | 2800 |
| `MAX_SPAWN_PER_TICK` | 3600 |

### 6.4 烟花构建

`FireworkPreset.buildScene(scale, yaw, text, frames, lifeScale, effects)`：

- 根据 `family` switch 生成主层（`burst` / shape 点集 / 文字层）。
- 主层 `Seed`：位置 + RGB + alpha；`layer.customExpr` 是 `FireworkExpr` 表达式。
- 物理：`v = K·d·D^t`，`vy -= G·t`，`alpha = 1-t·fade`，颜色 `*=decay`，可选闪烁。
- 1.6 变化：颜色 `ColorUtil.vivid(...,0.38)`；主星 decay 提到 0.9995；闪烁最低 55%；
  平面图案不再叠 3 层，而是 `w=u*0.16` 的轻微弧面；`Noise` 给每个 seed 的 X/Y/Z 速度、颜色、文字位置加扰动。
- `EffectParams` 的 6 个倍率在 buildScene 中乘到 gravity/twinkle/trail/debris/smoke/glitter。

### 6.5 634 个预设怎么来的

| 来源 | 数量 |
| --- | --- |
| 常规预设（`FireworkRegistry` 静态注册） | 194（含 5 个文字烟花与 1.4 新增 42 个） |
| 节日预设（`FestivalPresets.register`） | 440（22 节日 × 20） |
| **总计** | **634** |

- 家族：**59** 个（`FireworkFamily`）。
- 节日：**22** 个（`Festival`）。
- 节日预设命名：`节日·家族·金/彩/银/红/幻`，按照 4 种配色 + 主色循环。
- 节日分类在 UI 中有独立过滤：`< 节日名 >`。

---

## 7. 数据模型与持久化

### 7.1 Show / Shot JSON

`config/particlepanel/shows/<名字>.json`（`ShowStore.dir()`）：

```json
{
  "formatVersion": 1,
  "name": "示例烟花秀",
  "originMode": "MANUAL",
  "manualX": 0.0, "manualY": 80.0, "manualZ": 0.0,
  "loop": false,
  "launchTrails": true,
  "sounds": true,
  "shots": [
    {
      "presetId": "peony_red",
      "time": 0,
      "duration": 130,
      "offX": 0, "offY": 12, "offZ": 0,
      "spreadX": 0, "spreadY": 0, "spreadZ": 0,
      "scale": 3.0,
      "launch": true, "sound": true, "enabled": true,
      "text": "",
      "colorFrames": [{"at": 0.0, "rgb": 16711680}],
      "effects": {
        "gravity": 1.0, "twinkle": 1.0, "trail": 1.0,
        "debris": 1.0, "smoke": 1.0, "glitter": 1.0
      }
    }
  ]
}
```

- `duration=0` 表示“用预设默认寿命”；`effectiveDuration()` 计算。
- `scale` 默认 **3.0**（1.5 起）。
- `originMode`：`PLAYER`（面前）、`CROSSHAIR`（准星）、`MANUAL`（自定义）、`FEET`（脚下）。
- `Shot.copy()` 现在会复制 `effects`（1.6 修复）。

### 7.2 配置/状态文件

| 路径 | 内容 |
| --- | --- |
| `config/particlepanel/shows/*.json` | 用户保存的烟花秀 |
| `config/particlepanel/stash.json` | 播放结束后自动暂存 / 手动暂存 |
| `config/particlepanel/exports/<safe>/` | 导出目录：`show.json`、`command.txt`、`README.txt`、结构文件、数据包 zip |
| `config/particlepanel/shortcuts.json` | 自定义快捷键 |
| `config/particlepanel/tutorial_seen` | 10 页说明已看过 |
| `config/particlepanel/guide_seen` | 5 步交互引导已看过 |

### 7.3 导出产物布局

`<exportRoot>/<safe>/`（`exportRoot` 默认 `config/particlepanel/exports`，UI 可改）：

- `show.json` — 完整烟花秀
- `command.txt` — `/function particlepanel:<safe>`
- `README.txt` — 放置/复刻说明
- `<safe>.nbt` 或 `<safe>.litematic` — 结构文件
- `<safe>_datapack.zip` — 数据包
- `schematics/<safe>.litematic` — 同时复制到 gameDir 的投影目录
- `saves/<世界>/datapacks/particlepanel_<safe>.zip` — 单机自动安装
- `generated/minecraft/structure/<safe>.nbt` — 单机原版结构

`<safe>` = `sanitize(show.name)` + `_` + `Integer.toHexString(name.hashCode() & 0xFFFF)`。

---

## 10. AI 编排

`ShowGenerator.Settings`：

```java
durationSeconds=60;
theme=0;            // 0..5
festivalId=null;    // 22 个节日之一或 null
density=1;          // 0..2
scale=1;            // 0..2（但 1.5 起所有镜头固定 scale=3）
patternPercent=30;  // 图案占比
finale=true;        // 结尾齐射
```

- 主题池：`THEME_FAMILIES` 6 组；节日池优先 `byFestival`。
- 每发：`time` 随机、`duration=70..200`、`launch` 90%、`spread`、`scale=3`、`effects` 随机。
- 位置：`chooseOffset` 18 个候选，检查前后 160 tick 内其他 shot 的 3D 距离，目标 >30 格。
- 生成后复制当前 `Show` 的原点（重要：否则默认 0,80,0 导致看不见）。
- 生成前 `ShowStore.stash(this.show)`。

**它不是机器学习**，是模板/规则生成器；改风格主要改 `ShowGenerator` 的池和参数。

---
