<div align="center">

<img src="src/main/resources/assets/particlepanel/icon.png" width="96" alt="ParticlePanel Icon" />

# 🎆 ParticlePanel · 粒子面板 & 烟花秀

**为 Minecraft 26.1.2（Fabric）打造的游戏内粒子预设面板 & 634 预设拟真烟花秀编辑器**  
*An in-game particle preset panel & 634-preset fireworks show editor for Minecraft 26.1.2 (Fabric), powered by [AnotherColorBlock (ParticleEx)](https://github.com/noone89A/AnotherColorBlock).*

<p>
  <strong>简体中文</strong> · <a href="README.zh-TW.md">繁體中文</a> · <a href="README.en.md">English</a> · <a href="README.ja.md">日本語</a>
</p>

<p>
  <a href="https://github.com/jiaotianjian67/particlepanel/releases/latest">
    <img src="https://img.shields.io/github/v/release/jiaotianjian67/particlepanel?label=Release&color=ff6b6b" alt="Latest Release" />
  </a>
  <a href="https://github.com/jiaotianjian67/particlepanel/releases">
    <img src="https://img.shields.io/github/downloads/jiaotianjian67/particlepanel/total?label=Downloads&color=4ecdc4" alt="Total Downloads" />
  </a>
  <img src="https://img.shields.io/badge/Minecraft-26.1.2-62b47a?logo=minecraft" alt="Minecraft 26.1.2" />
  <img src="https://img.shields.io/badge/Loader-Fabric%200.17+-dbd0b4" alt="Fabric Loader 0.17+" />
  <a href="https://github.com/noone89A/AnotherColorBlock">
    <img src="https://img.shields.io/badge/Requires-AnotherColorBlock%20(ParticleEx)-f59e0b?logo=github" alt="Requires AnotherColorBlock" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/jiaotianjian67/particlepanel?color=blue" alt="License GPL-3.0" />
  </a>
  <a href="https://github.com/jiaotianjian67/particlepanel/stargazers">
    <img src="https://img.shields.io/github/stars/jiaotianjian67/particlepanel?style=flat&color=yellow" alt="GitHub Stars" />
  </a>
</p>

[📥 下载与安装](#download) · [🖼️ 效果预览](#showcase) · [✨ 核心特性](#features) · [🚀 快速上手](#quickstart) · [🧱 命令方块复刻](#export) · [📦 前置关联](#credits) · [📈 项目增长](#star-history)

<br />

<img src="screenshots/fireworks_show.png" width="820" alt="ParticlePanel 烟花秀升空与爆炸预览" />

</div>

---

<a id="download"></a>

## 📥 下载与安装

> [!IMPORTANT]
> 本模组是 **[AnotherColorBlock（ParticleEx）](https://github.com/noone89A/AnotherColorBlock)** 的扩展模组，**必须同时安装前置模组与 Fabric API** 才能运行；若缺少前置，Fabric 会拒绝加载以避免半加载异常。

### 📦 最新版本下载

- **GitHub Releases 下载页**：👉 **[ParticlePanel Releases（最新正式版 v1.8.0+26.1.2）](https://github.com/jiaotianjian67/particlepanel/releases/latest)**
- 每次发布提供以下资产：
  - `particlepanel-<版本>+26.1.2.jar` — 模组本体（客户端 + 服务端通用）
  - `SHA256SUMS.txt` — 校验和文件

### 🧩 运行环境与依赖对照表

| 依赖项 | 要求版本 | 说明 / 获取地址 |
| --- | --- | --- |
| **Minecraft** | `26.1.2`（`>=26.1 <26.2`） | 需要 Java 25（启动器自带 `java-runtime-epsilon` 即可） |
| **Fabric Loader** | `>=0.17.0` | 已在 `0.19.3` 上完成回归验证 |
| **Fabric API** | `0.153.0+26.1.2` | [FabricMC/fabric](https://github.com/FabricMC/fabric) |
| **AnotherColorBlock (`particleex`)** | `26.1.2`（`>=1.0.0`） | **必需前置**：[noone89A/AnotherColorBlock](https://github.com/noone89A/AnotherColorBlock)（[Releases](https://github.com/noone89A/AnotherColorBlock/releases)） |

### 🔧 安装与部署方式

1. 下载并放入 `mods/` 目录：
   - `AnotherColorBlock-26.1.2.jar`
   - `fabric-api-0.153.0+26.1.2.jar`
   - `particlepanel-1.8.0+26.1.2.jar`（来自本仓库 [Releases](https://github.com/jiaotianjian67/particlepanel/releases/latest)）
2. **单机游玩**：直接启动 Minecraft `26.1.2` Fabric 客户端即可。
3. **多人服务器复刻**（`environment: "*"`）：
   - 仅自己预览粒子：只装客户端即可；
   - 使用「命令方块导出 + 按钮全服复刻演出」：**服务端与所有观看演出的客户端**都需要安装 ParticlePanel + AnotherColorBlock（纯原版客户端看不到粒子）。

---

<a id="showcase"></a>

## 🖼️ 效果预览

| 🎆 烟花秀编辑器（缩略图库 + 多轨时间线） | 🎇 升空尾迹与爆炸演出 |
| :---: | :---: |
| ![烟花秀编辑器](screenshots/fireworks_ui.png) | ![烟花演出](screenshots/fireworks_show.png) |

| ✍️ 中文 / 自定义文字烟花 | 🎨 颜色关键帧与取色器 |
| :---: | :---: |
| ![文字烟花](screenshots/fireworks_text.png) | ![取色器](screenshots/fireworks_picker.png) |

| 🤖 AI 一键编排 | 🏮 22 个节日专属模板 |
| :---: | :---: |
| ![AI 编排](screenshots/fireworks_ai.png) | ![节日模板](screenshots/fireworks_festival.png) |

| 🧱 命令方块 / 数据包导出 | ⏱️ 时间线（时长标签与拖拽编辑） |
| :---: | :---: |
| ![命令方块导出](screenshots/fireworks_export.png) | ![时间线](screenshots/fireworks_timeline.png) |

<details>
<summary>📸 查看更多截图（粒子面板 / 44 种烟花一览 / 交互引导 / 粒子场景）</summary>

| 🎛️ 粒子预设面板 | ✨ 粒子场景展示 |
| :---: | :---: |
| ![粒子面板](screenshots/panel.png) | ![粒子场景展示](screenshots/showcase.png) |

| 🎇 44 种经典烟花一览 | 🧭 5 步交互式高亮引导 |
| :---: | :---: |
| ![烟花一览](screenshots/fireworks_gallery.png) | ![交互引导](screenshots/fireworks_guide.png) |

</details>

---

<a id="features"></a>

## ✨ 核心特性

### 0. 🖥️ Axiom 风格 3D 视口工作区 & 主题动效体系（`v1.7.1`）
- **四边停靠实时视口**：左素材库、右参数面板、下时间轴、中央 100% 透明实时 3D 游戏世界，粒子面板与烟花秀在顶部标签栏并列共享同一视口，支持 `Tab` 隐去全 UI / 手持物品 / 第三方 HUD（退出完整还原）及任意子界面按打开键（默认 `P`）一键退出。
- **自由编辑器相机 & 哑光 3D Gizmo**：从玩家当前眼位零跳变接管相机（兼容 Voxy 等远景 LOD），支持 Orbit/Pan/Fly/Focus/Modal Grab 与烟花发射/爆炸点抛物线编辑（默认移动整体、`Alt` 单点、`Ctrl` 0.5 格吸附）。
- **5 套定制主题 & SDF 抗锯齿圆角**：内置 `Axiom`（默认）、`VS`、`VS Code`、`Google`、`Win磁贴` 主题，支持透明度/圆角/字号（`100%` 基准）滑条与右侧 2D HSV 取色器；采用 4× 超采样解析 SDF 同心圆角与零闪烁 Unicode 码点高清字体引擎（36 项字体下拉抽屉 + 墨迹光学居中）。
- **实时 3D 交互预设图库**：粒子系统与烟花秀双图库支持左键拖拽 3D 旋转视角、双击复位、实时 3D 迷你坐标轴、试放预览与一键加入。

### 1. 🎆 烟花秀编辑器（634 个预设）
- **庞大预设库**：**59 个烟花家族** × 2~5 种配色 = **194 个常规预设**，外加 **22 个节日** × 20 个节日专属预设 = **440 个节日预设**，总计 **634 个预设**。
- **v1.6.0 视觉升级**：
  - 同色系全亮配色（`vivid` 提亮）、主星亮度几乎不衰减、闪烁最低保留 55% 不闪黑；
  - 柏林噪声扰动每颗星点的速度、颜色与文字点阵，降低机械网格感；
  - 平面图案采用轻微弧面替代三层叠厚，放射状散开每粒拥有独立速度扰动。
- **拟真物理引擎**：矢量初速度 + 空气阻尼 + 重力加速度 + 爆心闪光 + 烟尘云 + 燃烧坠落物与风漂移；扁平图案按玩家朝向自动旋转；支持 6 项逐镜物理倍率（重力 / 闪烁 / 尾焰 / 碎屑 / 烟尘 / 金粉）。
- **文字烟花**：支持中英文/数字（最多 24 字），通过 AWT 字体栅格化为点阵（自动匹配中文字体，缺字体时退化为环形）。
- **颜色关键帧 & 取色器**：每发可添加最多 5 个颜色关键帧，沿寿命平滑插值，内置 R/G/B 渐变条、HEX 输入与 16 色快捷面板。
- **多轨时间线**：自动错开轨道、显示「时长 X 秒」标签、左键拖动改时间、拖右边缘改时长（0.5s~40s）、滚轮平移、`-`/`+` 缩放，支持播放结束自动暂存 / 手动暂存 / 快速回滚恢复。

### 2. 🎛️ 粒子预设面板（14 种几何 × 22 种粒子 × 12 种运动）
- 一键叠加多个几何图层，实时调整粒子类型、单色/渐变/彩虹模式、透明度、半径、粒子数、抖动、厚度、运动强度、寿命、延迟与偏移。
- 支持 `面前` / `准星` / `自定义` / `脚下` 原点与循环生成，场景保存至 `config/particlepanel/scenes/<名字>.json`。

### 3. 🤖 AI 编排与交互式引导
- **AI 编排**：配置总时长（10 秒 ~ 10 分钟）、6 大主题（浪漫 / 震撼 / 喜庆 / 梦幻 / 科技 / 自然）、22 个节日池、密度、规模、图案占比与结尾齐射，自动检测同时段 3D 距离避让，随机每发时间、时长、升空与散布。
- **交互引导**：首次打开烟花秀自动开启 **5 步高亮交互引导**；面板「帮助」可打开 **10 页完整参考说明**；左/右/下三区均配备可拖动滚动条与完整剪辑快捷键（可重绑）。

<details>
<summary>📚 展开参考明细（14 种面板预设 / 12 种运动 / 59 个烟花家族 / 物理参数表）</summary>

#### 粒子面板：14 种形状预设与 12 种运动方式
- **形状预设**：球体（斐波那契球面）、圆环、双螺旋、心形、五角星、银河（四旋臂）、烟花、雪花（六向分叉）、DNA 双螺旋、立方体（12 条棱）、波浪网格、龙卷风、漩涡、行星轨道（三倾角轨道环）。
- **运动方式**：`静止`、`绕Y轴旋转`、`绕Z轴旋转`、`向外扩散`、`向内收缩`、`上升`、`下落`、`螺旋上升`、`波浪起伏`、`彩虹循环`、`闪烁`、`倾斜环绕`。

#### 烟花家族分类（59 家族 / 634 预设）
| 分类 | 包含烟花家族 |
| --- | --- |
| **球形** | 牡丹、菊花、柳树、银冠、星云、蜂群、蒲公英、闪烁、爆裂、变色、水母、十字裂变、马尾、金粉、群星 |
| **环形** | 环蕊、圆环、双环、三环、土星、斜环 |
| **图案** | 心形、五角星、六角星、十字、交叉、雪花、笑脸、蝴蝶、玫瑰、莲花、立方、银河、螺旋、菱形、三角、音符、幽灵 |
| **特效** | 椰树、瀑布、孔雀、扇面、风车、波浪、龙卷、鱼群、降落伞、银蛇 |
| **组合** | 球中球、双层爆、三层爆、多级爆 |
| **地面** | 火山、喷泉、地面礼花 |
| **火箭** | 彗星、流星、火箭 |
| **文字** | LOVE、2026、你好、新年快乐、自定义（最多 24 字） |
| **节日（×22）** | 每个节日 20 个专属预设（共 440 个），可在库顶部 `< 节日名 >` 切换 |

#### 拟真物理参数对照（表达式变量：`x y z t cr cg cb alpha vx vy vz dx dy dz ddis cx cy cz`）
| 项 | 表达式 / 说明 | 默认值参考 |
| --- | --- | --- |
| 主星速度 | `vx = K·dx·D^t` | `K=3.0`, `D=0.72` |
| 重力加速度 | `vy -= G·t` | 普通 `0.0008`，柳树 `0.0032`，椰树 `0.0030` |
| 亮度衰减 | `cr/cg/cb *= C` | 主星几乎不衰减（`0.9995`） |
| 透明度 | `alpha = max(0, 1 - t/L)` | `L` = 粒子寿命 |
| 闪烁 | `(b + (1-b)·|sin(t·f)|)` | 最低保留 55% 亮度 |
| 烟尘 / 坠落物 | 慢速上浮烟尘 + 大重力长寿命风漂移碎屑 | 逐发倍率可在 `EffectParams` 调节 |

</details>

---

<a id="quickstart"></a>

## 🚀 快速上手

| 打开方式 | 按键 / 命令 |
| --- | --- |
| 粒子面板 | 按 **P** 键（可在按键设置修改）或输入 `/ppanel` |
| 烟花秀编辑器 | 粒子面板底部「**烟花秀**」按钮，或输入 `/fireworks` |

### 推荐制作流程
1. 在左侧烟花库挑选预设点进时间线（缩略图直观展示爆开形态）；
2. 在底部时间线左右拖动排时间、拖右边缘改时长，或在右侧微调偏移 / 随机散布；
3. 点「**预览这一发**」检查单发效果，或「**播放**」预览整场（支持循环）；
4. 满意后「**保存**」为 `config/particlepanel/shows/<名字>.json`，也可用「**AI编排**」先生成底稿再精修。

> **默认快捷键**（可在编辑器「键位」弹窗逐项自定义）：  
> `Delete` 删除选中镜头 · `Ctrl+C` / `Ctrl+V` 复制粘贴 · `Ctrl+D` 再制 · `Ctrl+S` 保存 · `Ctrl+Z` / `Ctrl+Y` 撤销重做 · `Space` 播放/停止

---

<a id="export"></a>

## 🧱 命令方块导出与多人复刻

点击烟花秀底部「**导出**」，即可把整场演出打包为可一键按按钮触发的方块结构：

1. 选择结构格式：**原版结构 `.nbt`** 或 **Litematica 投影 `.litematic`**（支持浏览选择导出目录）；
2. 模组自动生成数据包函数 `particlepanel:<结构名>`，并把短指令 `/function particlepanel:<结构名>` 复制到剪贴板；
   - 单机自动写入 `saves/<世界>/datapacks/`，在游戏内执行 **`/reload`** 生效；
   - 原版结构写入 `generated/minecraft/structure/`，投影写入 `schematics/`；
3. 执行 `/place template minecraft:<结构名>`（或用结构方块加载）放置 **底座 + 命令方块 + 石质按钮**；
4. 按下按钮后，命令方块调用 `/ppanelplay <base64>`，服务端通过网络包将整场演出广播给所有安装了 ParticlePanel + AnotherColorBlock 的客户端完整复刻。

### ⚠️ 性能与注意事项
- 粒子面板单场景建议不超过 `6000` 粒子；`Runner` 内置总上限 `MAX_TRACKED = 45000`、`MAX_SPAWN_PER_TICK = 3600`。
- 打开编辑器界面时世界不会暂停，请注意周围安全并站在开阔处向天空播放。
- 仅支持 Minecraft `26.1.x`；Litematica `.litematic` 导出尚未在真实 Litematica 运行环境中加载实测，优先建议使用原版 `.nbt`。

---

## 📋 版本更新日志

- **v1.8.0**：**真实烟花物理引擎重构 & 全链路深度性能优化正式版**——参考 [DynFirework](https://github.com/TianKong-y/DynFirework) 物理动力学重构二阶空气阻力、黑体冷却、双/三连裂、菊花/柳树/棕榈/交叉分裂/噼啪/频闪与同步 3D 预览/图库渲染；夜间强制全亮并针对 Iris（`iterationT+3.2.0`）调校无过曝高饱和色彩与清晰星头；引入 `UiFrameCache` 离屏 UI 帧缓存（静置 >1400 FPS）、UI 图元合批、`ParticleVertexBatch` 连续顶点批量准备、持久星头与三维弧长距离采样/视距面积守恒 LOD、连续迫击炮升空尾焰，以及 `O(N)` 单趟粒子回收/无双次碰撞单遍步进/零分配粒子提取，1080p 45 发固定压测无光影均帧率提升至 **214.3 FPS**、Iris 光影下提升至 **135.2 FPS**（详见 [优化与测试报告](docs/OPTIMIZATION_v1.8.0-beta.5.md)）。

- **v1.7.2**：**交互工作区与动效体验升级正式版**——支持停靠面板拖拽布局、智能吸附预览与 5 套布局预设保存；引入同心圆角、微交互脉冲动画、4× 超采样 SDF 折叠箭头与多级可折叠参数区；新增视口摄像机非线性速度滑条 + 数值框、动态自定义键位 Tooltip、全界面平滑阻尼滚轮、双轴滚动新样式烟花时间轴（对齐缩略图缩放），以及横向拉伸自动增列与临界阻尼 S 曲线重排动画的 3D 图库弹窗。
- **v1.7.1**：**视觉优化与 UI/动效重制正式版**——上线 Axiom 风格 3D 视口工作区、脱离玩家自由相机（Voxy 零跳变）、哑光 3D 坐标轴与发射/爆炸点抛物线编辑；新增 5 套可定制主题（`Axiom` 默认 / `VS` / `VS Code` / `Google` / `Win磁贴`）、透明度/圆角/字号滑条与 2D HSV 取色器；引入 4× 超采样解析 SDF 同心圆角、零闪烁 Unicode 高清系统字体（36 项抽屉 + 光学垂直居中）、粒子与烟花双 3D 交互预设图库，以及完整 HUD/手持物隐藏和多层级 `P` 键直关。
- **v1.6.0**：全面提亮（同色系拉满亮度、主星几乎不衰减、闪烁最低保留 55%）；星点速度/颜色与文字点阵加入柏林噪声扰动；平面图案改为轻微弧面；AI 编排时间/时长/升空/散布全随机；导出目录支持「浏览…」选择器；修复 `Shot.copy()` 复制 `effects`。

<details>
<summary>📜 查看历史版本（1.5.0 – 1.0.0）</summary>

- **1.5.0**：默认尺寸 3、发射尾焰缩小与引线火花、AI 同段避让、三区滚动条与滚轮分区、剪辑快捷键与自定义键位、5 步高亮交互引导、导出改用数据包函数 + 短 `/function` 指令。
- **1.4.0**：新增 14 个真实弹种 / 42 个常规预设与 22 个节日 × 20 专属预设（共 634）；新增 6 项物理倍率、10 页新手教程、AI 编排、原版 `.nbt` 与 `.litematic` 导出。
- **1.3.0**：弹体放大 1.35 倍，新增烟尘云/坠落物/风漂移、26 tick 三段加速升空、时长标签、暂存/恢复、命令方块 + `/ppanelplay` 服务端广播。
- **1.2.0**：矢量速度 + 阻尼 + 重力物理重做；新增文字烟花（支持中文）、缩略图、拖拽时间线、颜色关键帧与取色器。
- **1.1.0**：上线烟花秀系统与 `/fireworks` 命令。
- **1.0.0**：首个粒子预设面板版本（14 形状预设、多层组合、场景 JSON 存读）。

</details>

---

## 🛠️ 开发者与离线构建

本项目采用**无 Gradle 的离线 `javac` 构建**（Java 25 + 本机 Minecraft 26.1.2 客户端 jar），完整环境、架构、数据模型、导出细节与已知坑点请参阅：

- 📘 开发与交接全文：[HANDOFF.md](HANDOFF.md)
- 📌 开发与修改注意事项：[AGENTS.md](AGENTS.md)

```bash
# 在 Git Bash 中构建（产物输出至 dist/）
./build.sh

# 生成并运行回归测试（确认 [AUTOTEST] fw validate -> ok=634 bad=0 total=634）
python make_launcher.py TestWorld "-Dparticlepanel.autotest=both"
cmd //c test/run.bat
```

<details>
<summary>📂 源码目录结构（42 个 Java 源文件）</summary>

```text
src/main/java/com/particlepanel/
├─ ParticlePanelMain.java         # 通用入口：注册 ShowPayload 与 /ppanelplay
├─ ParticlePanelClient.java       # 客户端入口：快捷键、/ppanel、/fireworks、tick 驱动
├─ net/ShowPayload.java           # 服务端 -> 客户端整场演出数据包
├─ panel/                         # 数据模型、634 预设、物理表达式、AI 编排、结构/数据包导出
├─ ui/                            # Particle/Firework/Tutorial 界面、取色器、快捷键配置
└─ dev/DevAutoTest.java           # 仅 -Dparticlepanel.autotest=... 时启用的自测套件
```

</details>

---

<a id="credits"></a>

## 📦 前置模组与致谢

- **核心前置模组**：[**AnotherColorBlock (`particleex`)**](https://github.com/noone89A/AnotherColorBlock)（作者：`noone89`，基于 CC0 协议原模组 *AnotherColorBlock* 的社区维护版，采用 **GNU GPL-3.0** 协议）  
  ParticlePanel 并非独立粒子渲染引擎——所有粒子的实际生成与渲染管线均直接依托 `AnotherColorBlock` 的 `ParticleUtil` 等基础能力构建，未复制或重打包前置模组源码。请务必前往原仓库支持或下载匹配版本（[Releases](https://github.com/noone89A/AnotherColorBlock/releases)）。
- **物理与视觉参考**：[**TianKong-y/DynFirework**](https://github.com/TianKong-y/DynFirework)（采用 **GNU GPL-3.0** 协议）
  本模组 `1.8.x` 系列的真实烟花动力学参考（二次空气阻力/终端速度重力垂坠、高光全亮黑体冷却尾迹、Crossette/Crackle/Strobe 等烟花物理学行为设计）灵感源自开源项目 `DynFirework`，并在本项目中以干净的 Java 原生实现重新构建；感谢原作者的探索与开源贡献。
- **依赖框架**：[Fabric Loader](https://github.com/FabricMC/fabric-loader) & [Fabric API](https://github.com/FabricMC/fabric)
- **开源协议**：本项目以 **[GNU GPL-3.0](LICENSE)** 协议开源，与前置模组 `AnotherColorBlock` 及参考项目 `DynFirework` 的 GPL-3.0 协议完全兼容；本项目与 `noone89`、`DynFirework` 作者、原 CC0 作品作者及 Mojang Studios 均无任何隶属、赞助或认可关系。

### 🤝 贡献者 / Contributors

- **[jiaotianjian67](https://github.com/jiaotianjian67)** — 项目发起人与维护者 / Project Creator & Maintainer
- **GPT (OpenAI)** — AI 协作贡献者（早期架构、烟花系统与核心逻辑协作开发）
- **Antigravity (Google DeepMind)** — AI 协作贡献者（1.7.x 视觉与 UI/动效重制、工程测试与发布协作）

---

<a id="star-history"></a>

## 📈 项目增长 · Star History

<div align="center">

<p>
  <img src="https://img.shields.io/github/stars/jiaotianjian67/particlepanel?style=for-the-badge&color=facc15" alt="Stars" />
  <img src="https://img.shields.io/github/forks/jiaotianjian67/particlepanel?style=for-the-badge&color=38bdf8" alt="Forks" />
  <img src="https://img.shields.io/github/downloads/jiaotianjian67/particlepanel/total?style=for-the-badge&color=34d399" alt="Downloads" />
  <img src="https://img.shields.io/github/issues/jiaotianjian67/particlepanel?style=for-the-badge&color=fb7185" alt="Issues" />
</p>

<a href="https://www.star-history.com/#jiaotianjian67/particlepanel&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=jiaotianjian67/particlepanel&type=Date&theme=dark" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=jiaotianjian67/particlepanel&type=Date" />
    <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=jiaotianjian67/particlepanel&type=Date" />
  </picture>
</a>

</div>
