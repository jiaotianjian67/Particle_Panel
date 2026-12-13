<div align="center">

<img src="src/main/resources/assets/particlepanel/icon.png" width="76" alt="ParticlePanel" />

# ParticlePanel

**简体中文** · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md)

**在 Minecraft 里设计粒子场景，编排一场从升空到落幕的烟花秀。**

634 个烟花预设 · 22 组节日主题 · 多轨时间线 · 命令方块复刻

[![Minecraft 26.1.2](https://img.shields.io/badge/Minecraft-26.1.2-34765e)](#download) [![Fabric](https://img.shields.io/badge/Fabric-0.17.0%2B-665785)](#download) [![Downloads](https://img.shields.io/github/downloads/jiaotianjian67/Particle_Panel/total?color=256b9c)](https://github.com/jiaotianjian67/Particle_Panel/releases) [![GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-485466)](LICENSE)

**[下载正式版 1.8.0](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0)**　·　[试用 1.8.1-beta.1](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.1-beta.1)　·　[更新记录](https://github.com/jiaotianjian67/Particle_Panel/releases)

<a id="showcase"></a>

![45 发烟花秀，金色尾迹与红色牡丹在夜空交叠](screenshots/night/skyline.png)

<sub>45 发烟花秀，金色尾迹与红色牡丹在夜空交叠 · ParticlePanel 1.8.0 · Iris / iterationT 3.2.0 High · 1920 × 1080</sub>

[安装与版本](#download) · [第一场烟花秀](#quickstart) · [粒子场景](#particles) · [界面与画质](#quality) · [外观预览](#appearance) · [导出与多人演出](#export) · [开发与致谢](#credits)

</div>

<a id="download"></a>

## 安装与版本

在 **Minecraft 26.1.2** 中使用 Java 25 和 Fabric Loader 0.17.0 以上版本。将下面三个模组放入同一个游戏实例的 `mods/` 目录，重启游戏。

1. [Fabric API](https://github.com/FabricMC/fabric/releases) · `0.153.0+26.1.2`
2. [AnotherColorBlock (ParticleEx)](https://github.com/noone89A/AnotherColorBlock/releases) · `AnotherColorBlock-26.1.2.jar`
3. **ParticlePanel** · 下面两个版本只装一个。

| 版本 | 用途 |
| --- | --- |
| [1.8.0](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0) | 推荐首次使用。包含连续升空尾迹、3D 图库、多轨时间线与命令方块导出。 |
| [1.8.1-beta.1](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.1-beta.1) | 想要更饱满的大球体、更细的尾迹，或想关闭爆炸烟雾时选预发布版。 |

> 正式版文件名为 `particlepanel-1.8.0+26.1.2.jar`，可用发布页的 `SHA256SUMS.txt` 校验。下文均为游戏内夜景实拍。光影可选，实际亮度和辉光随光影包而异。

<a id="quickstart"></a>

## 第一场烟花秀

输入 `/fireworks` 直接打开编辑器，也可以按 **P** 后切换顶部「烟花秀」。编辑时世界仍在运行，先找一片开阔的夜空。

![夜间编辑器，左侧预设库、中央实时烟花、右侧逐发参数和底部时间线](screenshots/night/timeline.png)

1. **选一发**。在左侧图库试放红牡丹，加入时间线。在右侧调整爆炸点，点「预览这一发」。
2. **排节奏**。再加一发金柳，向右拖到牡丹之后。拖片段右边缘改时长，按 **Space** 播放或停止。
3. **检查构图**。拖动视口手柄移动整发，按住 **Alt** 只移动一个端点，**Ctrl** 以半格吸附。按 **Tab** 隐藏或恢复界面。
4. **保存**。按 **Ctrl+S**。把 `config/particlepanel/shows/` 里的 JSON 发给朋友，对方就能接着编辑。

**剪辑快捷键**　`Ctrl+C` / `Ctrl+V` 复制与粘贴 · `Ctrl+D` 再制 · `Delete` 删除 · `Ctrl+Z` / `Ctrl+Y` 撤销与重做

<a id="features"></a>

### 从两发扩展到整场

| 在图库旋转查看烟花 | 心形烟花的夜空实拍 |
| :---: | :---: |
| ![在图库旋转查看烟花](screenshots/night/shells.png) | ![心形烟花的夜空实拍](screenshots/night/heart.png) |

- **造型**。634 个预设包括 194 个常规预设和 22 组节日主题，每组 20 个。拖动缩略图旋转预览，双击复位。
- **变化**。逐发调初速、阻力、重力和闪烁，用最多 5 个颜色关键帧控制变色。文字烟花支持最多 24 个字符。
- **编排**。「AI编排」在本地按主题、时长、密度和结尾齐射生成时间线。先生成 30 秒，再把最喜欢的几发移到高潮。

<details>
<summary>按演出效果选烟花</summary>

| 想要的画面 | 可以这样编排 |
| --- | --- |
| 圆形开场 | 先放牡丹，等轮廓散开后再接一发带长尾的菊花。 |
| 金色雨幕 | 让柳树在高处展开，留出几秒看星点下坠。 |
| 清晰图案 | 心形或文字单独占一拍，先从观众位置检查朝向。 |
| 分层收尾 | 左右交替放低空喷泉，最后在中央上空接多级爆。 |

</details>

<a id="particles"></a>

## 粒子场景

按 **P** 或输入 `/ppanel`。先加一个圆环，设为绕 Y 轴旋转，再叠一层上升的螺旋。逐层调整半径、颜色、数量和寿命。选择「面前」「准星」「自定义」或「脚下」作为原点，点「生成」看一次，或点「循环」持续播放。

| 从 3D 图库选择形状 | 在夜景中定位组合层 |
| :---: | :---: |
| ![从 3D 图库选择形状](screenshots/night/shapes.png) | ![在夜景中定位组合层](screenshots/night/scene.png) |

14 种形状、22 种粒子和 12 种运动可以组合使用。场景保存在 `config/particlepanel/scenes/`。粒子面板的预览仅自己可见。

<a id="quality"></a>

## 界面与画质

**1.8.0** · 顶栏「外观」可切换五套主题，调整透明度、字号和配色。「布局」可调整面板位置。烟花时间线的「键位」可修改快捷键。

<a id="appearance"></a>

### 外观预览 · 1.8.0

点击图片查看 1080p 原图。

**Axiom · 默认**

[![Axiom · 默认](screenshots/night/preset-axiom.png)](screenshots/night/preset-axiom.png)

下面四套预设使用同一夜景、镜头和时间线，方便对比标题栏、按钮和选中状态。

| **VS** | **VS Code** |
| :---: | :---: |
| [![VS](screenshots/night/preset-vs.png)](screenshots/night/preset-vs.png) | [![VS Code](screenshots/night/preset-vscode.png)](screenshots/night/preset-vscode.png) |

| **Google** | **Win 磁贴** |
| :---: | :---: |
| [![Google](screenshots/night/preset-google.png)](screenshots/night/preset-google.png) | [![Win 磁贴](screenshots/night/preset-windows-tile.png)](screenshots/night/preset-windows-tile.png) |

<details>
<summary>自定义颜色、字体与布局</summary>

| Axiom · 主题色与透明度 | Google · 取色器与配色 |
| :---: | :---: |
| [![Axiom · 主题色与透明度](screenshots/night/axiom.png)](screenshots/night/axiom.png) | [![Google · 取色器与配色](screenshots/night/theme.png)](screenshots/night/theme.png) |

| 字体选择与字号 | 圆角半径 · 6 px |
| :---: | :---: |
| [![字体选择与字号](screenshots/night/fonts.png)](screenshots/night/fonts.png) | [![圆角半径 · 6 px](screenshots/night/corners.png)](screenshots/night/corners.png) |

| 布局预设管理 | 浮动参数面板 |
| :---: | :---: |
| [![布局预设管理](screenshots/night/layouts.png)](screenshots/night/layouts.png) | [![浮动参数面板](screenshots/night/floating.png)](screenshots/night/floating.png) |

</details>

### 性能设置 · 1.8.1-beta.1

两个面板共用「设置 → 外观 / 键位 / 性能」。在「性能」里拖动滑条，松手保存，下一次爆炸生效。偏好仅保存在本机。

![细节强度与爆炸烟雾](screenshots/night/performance.png)

- 五档分别限制每颗星每游戏刻生成的普通尾迹粒子数（1–5）。默认第 4 档「细腻」，大球体按扩散幅度补星。
- 爆炸烟雾默认关闭，旧演出同样生效。开启后沿用每发的烟尘倍率。升空尾烟保留。
- 开光影时若密集演出卡顿，先试第 3 档「均衡」。全场追踪上限仍为 45,000，实际帧率取决于视角、分辨率、光影和同时爆炸的数量。

<a id="export"></a>

## 导出与多人演出

想让朋友一起看，可以把时间线导出为带石质按钮的命令方块结构。第一次建议使用原版 `.nbt`。

1. 点「导出」，选择原版结构。单机下模组会尝试将数据包和结构写入当前存档。检查导出提示，再执行 `/reload`。
2. 打开导出目录的 `command.txt`，复制其中的 `/function particlepanel:<名称>` 试播。使用文件里的实际名称，包含末尾短码。
3. 用同一名称执行 `/place template minecraft:<名称>`，按下结构上的按钮即可重播。

**多人服务器** · 服务端和每位观众都要安装上述三个模组。管理员需启用命令方块，将数据包 ZIP 放入服务器世界的 `datapacks/`，将 NBT 放入 `generated/minecraft/structure/`，再按上面步骤加载。

<details>
<summary>存档位置与导出文件</summary>

| 相对游戏实例目录的路径 | 用途 |
| --- | --- |
| `config/particlepanel/shows/` | 烟花秀 JSON |
| `config/particlepanel/scenes/` | 粒子场景 JSON |
| `config/particlepanel/stash.json` | 暂存的烟花秀 |
| `config/particlepanel/shortcuts.json` | 剪辑快捷键 |
| `config/particlepanel/firework-quality.txt` | 细节强度与爆炸烟雾 · 1.8.1-beta.1 |
| `config/particlepanel/exports/` | 默认导出位置，包含演出、命令、说明、结构和数据包 |

也可导出 `.litematic` 到 `schematics/`。尚未在 Litematica 中完成加载验证。

</details>

<a id="credits"></a>

## 开发与致谢

使用 JDK 25 和 Git Bash。先按 [环境说明](HANDOFF.md) 准备依赖和本地路径，再运行 `./build.sh`，产物位于 `dist/`。

[版本历史](https://github.com/jiaotianjian67/Particle_Panel/releases) · [1.8.0 性能记录](docs/optimization/benchmarks.md#b5) · [五档测试](docs/optimization/benchmarks.md#b6) · [版本关系图](docs/VERSIONS.md) · [反馈问题](https://github.com/jiaotianjian67/Particle_Panel/issues)

- [AnotherColorBlock / ParticleEx](https://github.com/noone89A/AnotherColorBlock) · 必需前置，提供粒子生成能力。
- [TianKong-y/DynFirework](https://github.com/TianKong-y/DynFirework) · 1.8.x 烟花物理与视觉设计参考，涵盖空气阻力、尾迹冷却、十字裂变和闪烁。无需另装。
- [Fabric Loader](https://github.com/FabricMC/fabric-loader) · [Fabric API](https://github.com/FabricMC/fabric)
- 维护者 [jiaotianjian67](https://github.com/jiaotianjian67) · 开发协作 GPT (OpenAI), Antigravity (Google DeepMind)

[GNU GPL-3.0](LICENSE) · 本项目独立开发，与 Mojang Studios 及上述模组作者无隶属关系。

<a id="star-history"></a>
<details>
<summary>Star History</summary>

[![Star History](https://api.star-history.com/svg?repos=jiaotianjian67/Particle_Panel&type=Date)](https://www.star-history.com/#jiaotianjian67/Particle_Panel&Date)

</details>
