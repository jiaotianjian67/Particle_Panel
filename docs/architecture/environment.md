# 项目定位 · 环境（必须一致） · 目录（整理后的结构） · 从零构建 · 从零运行测试 · 术语与外部依赖

> 迁自 1.8.1-beta.1 交接资料，保留历史章节号。旧路径、测试数据与手动命令仅供排障。日常操作见[开发流程](../workflow/development.md)。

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

## 16. 术语与外部依赖

- **ParticleEx / AnotherColorBlock**：本模组的前置，提供 `ParticleUtil.spawnParticle`、粒子类型、表达式 DSL（变量 `x y z t cr cg cb alpha vx vy vz dx dy dz ddis cx cy cz`）。
- **TianKong-y/DynFirework**（`https://github.com/TianKong-y/DynFirework`，GNU GPL-3.0）：`1.8.x` 真实烟花物理动力学（二次空气阻力/终端速度重力垂坠、高光黑体冷却尾迹及 Crossette/Crackle/Strobe 等烟花行为）的设计灵感来源，均以干净的 Java 原生实现重新编写。
- **表达式**：每条 `Layer.customExpr` 是 ParticleEx 每 tick 更新的公式；不要出现连续两个分号 `;;`（会导致解析失败）。
- **场景 Scene**：粒子面板的多图层组合；**烟花秀 Show**：时间线 + Shot 列表，两者不同。
- **burst**：烟花爆炸的主层；**火箭**：`ShowRunner` 的 26 tick 升空尾焰。
- **safe**：导出目录/函数名使用的安全名字（中文会被转写/替换 + hash）。
- **AUTOTEST**：`DevAutoTest` 的日志前缀。

---
