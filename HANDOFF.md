# ParticlePanel 交接文档 / HANDOFF

> **项目**：ParticlePanel（Fabric 模组，Minecraft 26.1.2，依赖 AnotherColorBlock / ParticleEx）
> **正式版**：`1.8.0+26.1.2` · **预发布版**：`1.8.1-beta.1+26.1.2`
> **最后更新**：2026-12-12
> **优化专题**：[按问题选读](docs/optimization/README.md) · [性能基准](docs/optimization/benchmarks.md)
> **读者**：接手本项目的另一个 AI 或工程师。读完本文 + `README.md` 即可从零构建、测试、继续开发。
> **原则**：`src/` 是唯一权威源码；`dist/` 是可直接安装的成品；`dev/patches` 只是历史补丁，不要把它们当作可重复执行的构建步骤。

---

## 下个版本待办 · 验证火花碰撞框同步

- [ ] **待复现**。已核对 [v1.8.0 的 ParticleLightMixin.java 第 412–421 行](https://github.com/jiaotianjian67/Particle_Panel/blob/v1.8.0/src/main/java/com/particlepanel/mixin/ParticleLightMixin.java#L412-L421) 和 [PR #36 原审查意见](https://github.com/jiaotianjian67/Particle_Panel/pull/36#discussion_r4897500570)。空中快速路径直接更新 `x/y/z`，没有同步碰撞框。接近方块切回 `move()` 时可能回跳或在错误位置碰撞。游戏内现象尚未复现。
- [ ] 固定预设、种子、镜头和方块布局，让同一条火花轨迹先通过空区再靠近方块。分别用 `-Dparticlepanel.optV5B=true` 与 `-Dparticlepanel.optV5B=false` 回放，对照切换前后的位置、碰撞框与首次碰撞点。
- [ ] 仅在复现后修正位置与碰撞框同步，并补充覆盖空中快速路径切回 `move()` 的回归用例。未复现则记录环境及对照结果，保留待查状态。

## 0. 30 秒速览

| 项 | 值 |
| --- | --- |
| 项目根目录 | `D:\AI Agent\FILES\Program\particlepanel` |
| 成品 jar | `dist\particlepanel-1.8.0+26.1.2.jar` |
| 源码包 | `dist\particlepanel-1.8.0+26.1.2-src.zip` |
| 说明文档 | `README.md`（用户向）、`HANDOFF.md`（本文，开发向） |
| 构建 | Git Bash 里执行 `./build.sh` |
| 测试 | `python make_launcher.py TestWorld "-Dparticlepanel.autotest=both"` 后跑 `test\run.bat` |
| 依赖 | Minecraft 26.1.2 + Fabric Loader 0.19.3 + Fabric API 0.153.0 + [AnotherColorBlock(ParticleEx)](https://github.com/noone89A/AnotherColorBlock) |
| 当前验证 | 634/634 预设通过，无崩溃；最终包 `both` 于 2026-12-08 14:33（2026-12-09 建仓前复跑通过） |
| 版本控制 | 已初始化 Git，托管于 `https://github.com/jiaotianjian67/particlepanel`（`origin/main`），无自动 CI；改动前请先提交或切分支 |

当前项目状态：可构建、可运行、可测试；功能完整度较高，但仍有少量“未在真实环境验证”的项（见第 12 节）。

---

## 1. 项目定位

这是一个 **Minecraft 26.1.2 Fabric 模组**，为另一个模组 **AnotherColorBlock**（mod id `particleex`）提供：

1. **粒子面板**：14 种形状预设、多层组合、参数编辑、场景存读、循环生成。
2. **烟花秀编辑器**：634 个烟花预设、可拖动时间线、颜色关键帧、文字烟花、AI 编排、导出为命令方块结构。
3. **导出/复刻**：数据包函数 + 原版结构 `.nbt` / Litematica `.litematic`，按按钮在服务端广播整场演出。
4. **教学/可用性**：界面内 5 步高亮交互引导、完整 10 页说明、可拖动滚动条、剪辑快捷键与自定义键位。

**不是**独立粒子引擎：粒子实际由 `particleex` 的 `ParticleUtil` + 表达式系统生成；本项目负责场景/烟花建模、UI、时间线、导出与网络同步。

---

## 2. 环境（必须一致）

### 2.1 绝对路径

| 用途 | 路径 |
| --- | --- |
| Minecraft 安装 | `E:\.minecraft` |
| 目标版本 | `E:\.minecraft\versions\26.1.2\26.1.2.jar` |
| 用户整合包 mods | `E:\.minecraft\versions\PWT&TACS\mods` |
| 测试整合包（启动器） | `E:\.minecraft\versions\PWT&TACS\PWT&TACS.json` |
| JDK 25 | `%APPDATA%\.minecraft\runtime\java-runtime-epsilon\bin`（`javac.exe`/`jar.exe`/`java.exe`） |
| 开发测试 gameDir | `<项目>\test` |
| 项目 Python（构建脚本用） | `%LOCALAPPDATA%\Programs\Python\Python38\python.exe`（任意 Python 3 均可） |

### 2.2 版本/API 事实

- Minecraft **26.1.2**，Java **25**（class major **69**）。
- Fabric Loader **0.19.3**，Fabric API **0.153.0+26.1.2**。
- 26.1 的类名/方法名与 1.20/1.21 不同，常用替换：
  - `ResourceLocation` → `Identifier`；`Identifier.fromNamespaceAndPath(ns, path)`
  - 渲染：`Screen.extractRenderState(...)` + `GuiGraphicsExtractor`（不是 `render(GuiGraphics,...)`）
  - 鼠标/键盘：`MouseButtonEvent` / `KeyEvent` / `CharacterEvent` record
  - 权限：`source.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS))`
  - 玩家消息：`LocalPlayer.sendSystemMessage(Component)`
  - 数据版本：`SharedConstants.WORLD_VERSION`；数据包格式：`SharedConstants.DATA_PACK_FORMAT_MAJOR`
  - 世界根目录：`LevelResource.ROOT`
- **不要引入 Gradle**。本机没有该项目的 Gradle 工程；构建是手写 `javac` + 本机 jar 的 classpath。

### 2.3 运行时依赖（服务端 + 客户端都要）

- **ParticlePanel** 本模组
- **AnotherColorBlock**（`particleex`，`AnotherColorBlock-26.1.2.jar`，仓库：[noone89A/AnotherColorBlock](https://github.com/noone89A/AnotherColorBlock)）
- **Fabric API**（`fabric-api-0.153.0+26.1.2.jar`）
- Fabric Loader

> `fabric.mod.json` 已声明 `"environment": "*"`：主入口在服务端注册 `/ppanelplay` 与数据包，客户端入口负责 UI/渲染。只装客户端可以自己玩；要让“命令方块导出/按钮复刻”在服务器工作，**服务端**也必须装 ParticlePanel + ParticleEx。

---

## 3. 目录（整理后的结构）

```
particlepanel/
├─ .gitignore                    # 排除 out/、dist/、test/、libs/、dev/archive/ 等本地产物
├─ LICENSE                       # GNU GPL-3.0 协议
├─ README.md                     # 用户向：模组展示、安装、玩法、截图、前置关联、版本历史
├─ HANDOFF.md                    # 本文：开发/交接
├─ AGENTS.md                     # 给接手 AI 的最短 checklist
├─ build.sh                      # 唯一的构建脚本（Git Bash）
├─ make_launcher.py              # 生成 test/run.bat（开发测试启动器）
├─ screenshots/                  # README 展示用截图（从 dist/screenshots 同步，随仓库提交）
├─ src/main/java/...             # 42 个 Java 源文件（权威源码）
├─ src/main/resources/           # fabric.mod.json、语言文件、图标
├─ libs/                         # 编译用依赖（gitignored）：fabric-api 子模块、particleex.jar、fabric-loader
├─ dist/                         # 成品（gitignored，通过 GitHub Releases 分发）：jar、源码 zip、SHA256SUMS.txt
├─ test/                         # 开发用 gameDir（gitignored，内含 mods、world、run.bat）
└─ dev/
   ├─ README.md                  # 说明 patches/ 与 archive/
   ├─ patches/                   # 历史一次性 patch_*.py（只做记录，不要执行）
   └─ archive/tmp/               # 早期解包 ParticleEx 类（gitignored），供查 API；构建不需要
```

`out/` 是 `build.sh` 每次重新生成的编译输出，已从根目录清理，不要手工编辑。

### 3.1 源码文件职责（42 个）

| 文件 | 职责 |
| --- | --- |
| `ParticlePanelClient.java` | 客户端入口：注册 P 键、`/ppanel`、`/fireworks`、数据包接收、tick 驱动、首次进入提示 |
| `ParticlePanelMain.java` | 通用入口：注册 `ShowPayload`、`/ppanelplay <base64>`（权限等级 2）、广播 |
| `net/ShowPayload.java` | 服务端→客户端整场 JSON 数据包（`particlepanel:play_show`，最大 4MB） |
| `panel/Shot.java` | 时间线中的一个镜头（预设、时间、时长、偏移、缩放、物理参数、颜色帧、文字） |
| `panel/Show.java` | 整场烟花秀（镜头列表、原点模式、循环、音效） |
| `panel/ShowCodec.java` | Show 的 JSON / compact / gzip+base64 编解码；服务端安全 |
| `panel/ShowStore.java` | 存档：`config/particlepanel/shows/*.json`、`stash.json`、按路径导入 |
| `panel/ShowRunner.java` | 播放整场：26 tick 火箭升空、按时间触发、音效、循环、结束自动暂存 |
| `panel/Runner.java` | 场景/烟花粒子的实际生成调度、预算/上限、清理、循环；`spawnTrailPuff/Head` |
| `panel/ShowGenerator.java` | AI 编排：主题/节日池、随机时长、避让位置、结尾齐射 |
| `panel/FireworkPreset.java` | 单个烟花的图层/几何/颜色/文字/物理构建（核心，体积最大） |
| `panel/FireworkRegistry.java` | 634 个预设注册表；`all/byId/byCategory/byFestival` |
| `panel/FireworkFamily.java` | 59 个烟花家族与分类 |
| `panel/Festival.java` | 22 个节日定义（id、中英文、三色、默认文字） |
| `panel/FestivalPresets.java` | 每个节日 20 个预设 × 22 = 440 个节日预设 |
| `panel/FireworkShapes.java` | 球形/环形/心形/星形/雪花/文字等几何点集 |
| `panel/FireworkExpr.java` | 弹道表达式：速度、阻尼、重力、alpha、闪烁、颜色帧/衰减 |
| `panel/FireworkText.java` | AWT 字体栅格化、中文字体回退、LRU 缓存 |
| `panel/FireworkPreview.java` | UI 缩略图点云计算与缓存 |
| `panel/Noise.java` | 确定性值噪声（Perlin 风格），给文字/图案/颜色加扰动 |
| `panel/ColorUtil.java` | HSV/RGB/hex/lerp/`vivid()` 提亮 |
| `panel/EffectParams.java` | 6 个逐镜物理倍率：重力/闪烁/尾焰/碎屑/烟尘/金粉 |
| `panel/Layer.java` | 粒子面板/烟花场景的图层数据模型 |
| `panel/Scene.java` | 粒子面板场景（多图层 + 原点） |
| `panel/Seed.java` | 预生成粒子种子（位置+颜色+alpha） |
| `panel/ColorFrame.java` | 颜色关键帧 `at`(0..1) + `rgb` |
| `panel/ColorMode.java` | 颜色模式（SOLID/GRADIENT/RAINBOW 等） |
| `panel/PresetKind.java` | 14 种粒子面板形状预设 |
| `panel/ShapeGen.java` | 粒子面板几何生成 |
| `panel/MotionKind.java` / `MotionExpr.java` | 粒子面板运动预设 → 表达式 |
| `panel/ParticleCatalog.java` | 22 种 ParticleEx 粒子类型 + 创建参数 |
| `panel/CommandExport.java` | 导出：base64、数据包函数、原版结构 NBT、Litematica v6 NBT、写盘、剪贴板 |
| `ui/Ui.java` | 绘制工具：文字、按钮、面板、滚动条、取色器色块 |
| `ui/PanelScreen.java` | 粒子面板 UI |
| `ui/FireworkScreen.java` | 烟花秀编辑器（约 3000 行，核心 UI） |
| `ui/TutorialScreen.java` | 10 页完整说明（参考手册；交互引导在 FireworkScreen 内） |
| `ui/TutorialState.java` | `tutorial_seen` / `guide_seen` 状态文件 |
| `ui/ShortcutConfig.java` | 可自定义快捷键，JSON 持久化 |
| `dev/DevAutoTest.java` | 仅 `-Dparticlepanel.autotest=...` 时启用的自测/截图 |

---

## 4. 从零构建

### 4.1 一次性检查

```bash
# 在 Git Bash 中
ls "E:/.minecraft/versions/26.1.2/26.1.2.jar"
ls "$APPDATA/.minecraft/runtime/java-runtime-epsilon/bin/javac.exe"
```

### 4.2 构建

```bash
cd "/d/AI Agent/FILES/Program/particlepanel"
./build.sh
# 输出：dist/particlepanel-1.6.0+26.1.2.jar
```

`build.sh` 做的事：

1. 用 `E:\.minecraft\libraries` 下固定版本的 Fabric Loader / LWJGL / Gson / Guava / Netty 等 + `libs/particleex.jar` + `libs/fabric-api/*.jar` 拼 classpath。
2. `javac -encoding UTF-8 --release 25 -proc:none -nowarn` 编译 `src/main/java` 下所有 `.java` 到 `out/classes`。
3. 复制 `src/main/resources` 到 `out/classes`。
4. `jar cf` 打包到 `dist/particlepanel-<VERSION>.jar`。

**注意**：
- 必须在 **Git Bash**（有 `cygpath`）里跑；PowerShell 直接跑会因路径分隔符/`cygpath` 失败。
- 版本号在 **两处**：`build.sh` 的 `VERSION=` 与 `src/main/resources/fabric.mod.json` 的 `version`。
- 修改 `libs/particleex.jar`/Fabric API 版本时，同步改 `build.sh` 的 classpath 与 `fabric.mod.json` 的依赖。

### 4.3 发布包

```bash
cp README.md dist/README.md
# 源码 zip：src/、libs/、build.sh、make_launcher.py、README.md、HANDOFF.md
# 具体打包命令见第 14 节
```

---

## 5. 从零运行测试

### 5.1 准备测试 gameDir

```bash
cd "/d/AI Agent/FILES/Program/particlepanel"

# 1) 测试 mods：ParticleEx + Fabric API + 本项目（三个 jar）
ls test/mods
#    AnotherColorBlock-26.1.2.jar
#    fabric-api-0.153.0+26.1.2.jar
#    particlepanel-1.6.0+26.1.2.jar

# 2) 复制一个测试世界（用你本机现成的世界；没有就新建一个）
rm -rf test/saves/TestWorld
cp -r "E:/.minecraft/versions/26.1.2/saves/新的世界" test/saves/TestWorld

# 3) 清掉旧日志/截图
rm -rf test/logs test/screenshots test/crash-reports

# 4) 生成 run.bat
PPWIDTH=1280 PPHEIGHT=800 \
python make_launcher.py TestWorld "-Dparticlepanel.autotest=both"

# 5) 启动（约 45~120 秒，取决于模式）
cd test
cmd //c run.bat
```

> `run.bat` 是生成物，包含 `--quickPlaySingleplayer TestWorld`、`--width/--height`、classpath 和系统属性。不要手工改 `run.bat` 当作源码。
> 测试客户端用离线账号 `Dev`；不是正版登录，Realms 报 401 属正常噪声。

### 5.2 查看结果

```bash
# 关键日志（应为 634/634）
grep "AUTOTEST" test/logs/latest.log | tail -30

# 截图
ls test/screenshots
```

常见的成功日志：

```
[AUTOTEST] fw validate -> ok=634 bad=0 total=634
[AUTOTEST] finished, tracked=820
[AUTOTEST] fw ai -> shots=44 sel=0 playing=false total=634 filtered=634 timeline=65.3s
[AUTOTEST] fw show tracked=8127 playing=true age=133
[AUTOTEST] wheel test editor 0 -> 84
```

### 5.3 Autotest 模式

| 模式 | 作用 | 大致耗时 |
| --- | --- | --- |
| `both` | 粒子面板 + 烟花校验（最常用回归） | 100–120s |
| `cmd` | 面板命令与基础交互 | 60s |
| `fwui` | 烟花秀全 UI：AI、节日、导出弹窗、引导、播放 | 120s |
| `fwtour` | 44 个经典烟花逐个预览 + 截图 | 100s |
| `fwshow` | 播放 8 发样例整场 | 65s |
| `fwphys` | 文字烟花物理/噪声检查 | 45s |
| `fwcmdtest` | 粒子命令测试 | 45s |
| `fwexport` | 导出 → 数据包 → `/reload` → 结构 → 按钮复刻 | 70–90s |
| `tutorial` | 10 页说明界面 | 45s |
| `fwnew` | 14 个新家族逐个截图 | 45s |
| `wheeltest` | 直接验证参数区滚轮 | 45s |

> `DevAutoTest` 在 `ParticlePanelClient` 的 tick 中调用；没有该属性时完全不生效，不会影响正常游戏。
> 测试会改变游戏状态（旁观、传送、时间 noon、清除粒子），只在 `test/` 环境跑。

### 5.4 停止

测试完成后关闭 Minecraft 窗口；若进程残留：

```powershell
Get-Process java | Where-Object { $_.MainWindowTitle -like 'Minecraft*' } | Stop-Process -Force
```

---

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

## 8. 导出/复刻细节（容易踩坑）

### 8.1 数据包函数（1.5 起）

- `buildDatapack(base64, safe)`：
  - `pack.mcmeta`：`{"pack":{"pack_format": SharedConstants.DATA_PACK_FORMAT_MAJOR, ...}}`
  - `data/particlepanel/function/<safe>.mcfunction`：一行 `ppanelplay <base64>`
  - 注意 26.1 数据包目录是 **`function` 单数**、`advancement` 单数。
- 结构内命令方块执行 `function particlepanel:<safe>`（短指令），不再塞 600+ 字符。
- 剪贴板复制 `/function particlepanel:<safe>`，聊天栏可直接执行（长度约 32 字符，不再受 256 字符限制）。
- 单机导出后需要 **`/reload`** 才能让新数据包函数生效（导出结果对话框会提示）。
- 多人：把 `_datapack.zip` 放到服务器的 `world/datapacks/`，`/reload` / `/datapack enable`。

### 8.2 原版结构 NBT

- 写 `generated/minecraft/structure/<safe>.nbt`（**structure 单数**，不是 structures）。
- 结构是 1×2×2：底座 + 命令方块 + 按钮；按钮朝向由原版结构方块格式决定。
- 列表元素编码不需要 type/name 头（曾在这里踩坑导致加载失败）。
- 放置：`/place template minecraft:<safe>` 或结构方块。

### 8.3 Litematica

- v6 布局：`Metadata`、`Regions/CommandPanel`、`palette`（air/stone/command_block/stone_button）、`BlockStates`（紧凑位打包）、`TileEntities`。
- 文件写到 `schematics/<safe>.litematic`。
- **未在真实 Litematica 里加载验证**（测试环境没有装 Litematica）；NBT 字段/结构做过解析校验，但不同 Litematica 版本可能要求不同 `Version`/`SubVersion`。优先用原版 `.nbt` 验证。

### 8.4 服务端/客户端要求

- 服务端：ParticlePanel + ParticleEx；`/ppanelplay` 需要权限等级 2（命令方块可执行）。
- 客户端：ParticlePanel + ParticleEx；纯原版客户端看不到粒子。
- 结构放在任意位置，烟花以命令方块位置为原点。

---

## 9. UI 功能清单（FireworkScreen）

左侧：烟花库，分类循环（全部/球形/环形/图案/特效/组合/地面/火箭/文字/节日）、节日 `< >`、滚动条、缩略图。
右侧：镜头参数（时间、时长、尺寸、偏移/随机、物理效果 6 项、颜色帧、文字、发射/音效/启用）；可拖动滚动条。
底部：时间线（可拖动改时间/右边缘改时长、缩放、滚轮平移、横向滚动条）、复制/删除/预览/暂存/恢复、播放/停止/清空/自动编排/AI编排/保存/读取/导出/教程/返回/关闭。
对话框：
- 导出格式选择（原版/Litematica、导出目录、浏览…）
- 导出结果（数据包/结构/短指令/放置步骤）
- AI 编排（时长/主题/节日/密度/规模/图案占比/结尾齐射）
- 读取（存档列表、路径输入、浏览、导入）
- 快捷键（键位重绑）
- 取色器
- 5 步高亮引导

### 9.1 快捷键

默认（`ShortcutConfig`，可改，存 `shortcuts.json`）：

| 键 | 动作 |
| --- | --- |
| Delete | 删除选中镜头 |
| Ctrl+C | 复制镜头 |
| Ctrl+V | 粘贴镜头 |
| Ctrl+D | 再制 |
| Ctrl+S | 保存 |
| Ctrl+Z / Ctrl+Y | 撤销 / 重做 |
| Space | 播放 / 停止 |

### 9.2 滚动

- 库/参数：鼠标滚轮；右侧滚动条可拖动。
- 时间线：滚轮平移、`-`/`+` 缩放、底部横向滚动条。
- 早期 bug：滚轮只判断 Y 不判断 X，永远滚左侧；1.5 已加左右区域判断。

### 9.3 引导

- 首次打开 `FireworkScreen` 且 `guide_seen` 不存在 → 自动开始 5 步高亮引导。
- 步骤：加烟花 → 拖时间线 → 调物理 → 播放 → 导出；点目标区域/「下一步」推进。
- 「教程」按钮重开；面板「帮助」打开 `TutorialScreen`（10 页完整说明）。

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

## 14. 发布流程（每次改完）

```bash
cd "/d/AI Agent/FILES/Program/particlepanel"

# 1) 构建
./build.sh

# 2) 回归
#   复制新 jar 到 test/mods（删旧同名/旧版本），清日志/截图，复制测试世界
cp dist/particlepanel-1.6.0+26.1.2.jar test/mods/
rm -f test/mods/particlepanel-1.5.0+26.1.2.jar
python make_launcher.py TestWorld "-Dparticlepanel.autotest=both"
# 启动 test/run.bat，确认 634/634、无 crash

# 3) 更新 README/HANDOFF 的版本、历史
# 4) 打包源码（含 HANDOFF）
cp README.md dist/README.md
python - <<'PY'
import os, zipfile
root = r"D:\AI Agent\FILES\Program\particlepanel"
out = os.path.join(root, "dist", "particlepanel-1.6.0+26.1.2-src.zip")
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    for top in ["src", "libs"]:
        for dp, dn, fn in os.walk(os.path.join(root, top)):
            for f in fn:
                p = os.path.join(dp, f)
                z.write(p, os.path.relpath(p, root))
    for f in ["build.sh", "make_launcher.py", "README.md", "HANDOFF.md"]:
        z.write(os.path.join(root, f), f)
PY

# 5) 校验和
cd dist && sha256sum particlepanel-1.6.0+26.1.2.jar particlepanel-1.6.0+26.1.2-src.zip README.md > SHA256SUMS.txt

# 6) 安装到用户整合包
cp particlepanel-1.6.0+26.1.2.jar "E:/.minecraft/versions/PWT&TACS/mods/"

# 7) 提交到 GitHub 并发布 Release
cd "/d/AI Agent/FILES/Program/particlepanel"
git add -A && git commit -m "release: 1.6.0+26.1.2"
git tag -a v1.6.0 -m "ParticlePanel 1.6.0+26.1.2"
git push origin main --tags
# 再通过 gh release create v1.6.0 dist/particlepanel-1.6.0+26.1.2.jar dist/SHA256SUMS.txt 上传成品 jar
```

---

## 15. 接手后的第一步（给下一个 AI）

1. 读 `HANDOFF.md`（本文）与 `README.md`。
2. 确认第 2 节的路径存在；不要联网下载依赖（本机已有）。
3. 跑 `./build.sh`，确认能出 jar。
4. 跑一次 `both` autotest，确认 634/634。
5. 打开 `dist/screenshots/fireworks_ui.png` / `fireworks_guide.png`，了解当前 UI。
6. 向用户确认要改什么；改 `src/`，不要改 `out/`/`dist/` 里的成品。
7. 每次改完：构建 → 回归 → 更新版本/文档 → 重打包 → 安装。

---

## 16. 术语与外部依赖

- **ParticleEx / AnotherColorBlock**：本模组的前置，提供 `ParticleUtil.spawnParticle`、粒子类型、表达式 DSL（变量 `x y z t cr cg cb alpha vx vy vz dx dy dz ddis cx cy cz`）。
- **TianKong-y/DynFirework**（`https://github.com/TianKong-y/DynFirework`，GNU GPL-3.0）：`1.8.x` 真实烟花物理动力学（二次空气阻力/终端速度重力垂坠、高光黑体冷却尾迹及 Crossette/Crackle/Strobe 等烟花行为）的设计灵感来源，均以干净的 Java 原生实现重新编写。
- **表达式**：每条 `Layer.customExpr` 是 ParticleEx 每 tick 更新的公式；不要出现连续两个分号 `;;`（会导致解析失败）。
- **场景 Scene**：粒子面板的多图层组合；**烟花秀 Show**：时间线 + Shot 列表，两者不同。
- **burst**：烟花爆炸的主层；**火箭**：`ShowRunner` 的 26 tick 升空尾焰。
- **safe**：导出目录/函数名使用的安全名字（中文会被转写/替换 + hash）。
- **AUTOTEST**：`DevAutoTest` 的日志前缀。

---

## 17. 当前产物与校验

构建完成后应存在：

- `dist/particlepanel-1.6.0+26.1.2.jar` — 成品（已安装到用户 mods）
- `dist/particlepanel-1.6.0+26.1.2-src.zip` — 源码（含 HANDOFF）
- `dist/README.md` — 用户说明
- `dist/SHA256SUMS.txt` — 校验和
- `dist/screenshots/` — UI/演出/导出/引导截图

> 版本/哈希以 `dist/SHA256SUMS.txt` 为准；如果源码改动后没有重新打包，两者会不一致。
