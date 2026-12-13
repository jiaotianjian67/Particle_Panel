<div align="center">

<img src="src/main/resources/assets/particlepanel/icon.png" width="76" alt="ParticlePanel" />

# ParticlePanel

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · **English** · [日本語](README.ja.md)

**Build particle scenes and choreograph fireworks in Minecraft, from the first launch to the finale.**

634 firework presets · 22 festival sets · Multitrack timeline · Command block playback

[![Minecraft 26.1.2](https://img.shields.io/badge/Minecraft-26.1.2-34765e)](#download) [![Fabric](https://img.shields.io/badge/Fabric-0.17.0%2B-665785)](#download) [![Downloads](https://img.shields.io/github/downloads/jiaotianjian67/Particle_Panel/total?color=256b9c)](https://github.com/jiaotianjian67/Particle_Panel/releases) [![GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-485466)](LICENSE)

**[Get stable 1.8.0](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0)**　·　[Try 1.8.1-beta.1](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.1-beta.1)　·　[Release notes](https://github.com/jiaotianjian67/Particle_Panel/releases)

<a id="showcase"></a>

![Golden trails and red peonies in a 45-shot night show](screenshots/night/skyline.png)

<sub>Golden trails and red peonies in a 45-shot night show · ParticlePanel 1.8.0 · Iris / iterationT 3.2.0 High · 1920 × 1080</sub>

[Installation](#download) · [Your first show](#quickstart) · [Particle scenes](#particles) · [Workspace and quality](#quality) · [Appearance gallery](#appearance) · [Export and multiplayer](#export) · [Development and credits](#credits)

</div>

<a id="download"></a>

## Installation

Use **Minecraft 26.1.2**, Java 25 and Fabric Loader 0.17.0 or later. Put these three mods in the same instance’s `mods/` folder and restart the game.

1. [Fabric API](https://github.com/FabricMC/fabric/releases) · `0.153.0+26.1.2`
2. [AnotherColorBlock (ParticleEx)](https://github.com/noone89A/AnotherColorBlock/releases) · `AnotherColorBlock-26.1.2.jar`
3. **ParticlePanel** · Install only one of the builds below.

| Build | Use |
| --- | --- |
| [1.8.0](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0) | Recommended for first-time users. Includes continuous launch trails, 3D galleries, a multitrack timeline and command block export. |
| [1.8.1-beta.1](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.1-beta.1) | Try the prerelease for fuller large shells, finer trails and a burst smoke switch. |

> Verify `particlepanel-1.8.0+26.1.2.jar` against the release’s `SHA256SUMS.txt`. All screenshots were taken in game at night. Shaders are optional. Brightness and bloom vary by shader pack.

<a id="quickstart"></a>

## Your first show

Enter `/fireworks` or press **P** and select the top fireworks tab (烟花秀). The world keeps running while you edit. Find a clear patch of night sky.

![Night editor with presets on the left, live bursts in the center, shot controls on the right and a timeline below](screenshots/night/timeline.png)

1. **Pick a shell.** Try a red peony in the left gallery and add it to the timeline. Adjust the burst point on the right and preview the shot (预览这一发).
2. **Set the rhythm.** Add a golden willow after the peony. Drag the clip to move it, or its right edge to change duration. Press **Space** to play or stop.
3. **Frame the shot.** Drag the gizmo to move both endpoints, hold **Alt** to move one, or **Ctrl** to snap to half blocks. **Tab** toggles the interface.
4. **Save.** Press **Ctrl+S**. Share the JSON from `config/particlepanel/shows/` so someone else can edit the show.

**Editing shortcuts**　`Ctrl+C` / `Ctrl+V` copy and paste · `Ctrl+D` duplicate · `Delete` delete · `Ctrl+Z` / `Ctrl+Y` undo and redo

<a id="features"></a>

### Build a full show

| Rotate shells in the gallery | A heart-shaped burst at night |
| :---: | :---: |
| ![Rotate shells in the gallery](screenshots/night/shells.png) | ![A heart-shaped burst at night](screenshots/night/heart.png) |

- **Explore the gallery.** Browse 194 standard presets and 22 festival sets of 20, for 634 presets in total. Drag a preview to rotate it and double-click to reset.
- **Shape each burst.** Tune speed, drag, gravity and twinkle. Add up to five color keyframes or write a message of up to 24 characters with a text preset.
- **Start with a draft.** The “AI编排” button runs a local procedural generator. Pick a theme, duration, density and finale. Try 30 seconds and move your favorite bursts to the climax.

<details>
<summary>Pick a shell for each part of the show</summary>

| Effect | Try this |
| --- | --- |
| Round opening | Start with a peony, then follow its expanding outline with a long-tailed chrysanthemum. |
| Golden rain | Place a willow high up and leave a few seconds for its stars to fall. |
| Readable shapes | Give hearts or text a beat of their own. Check the angle from the audience’s viewpoint. |
| Layered finale | Alternate low fountains on each side, then set off a multi-break shell high in the center. |

</details>

<a id="particles"></a>

## Particle scenes

Press **P** or enter `/ppanel`. Add a ring rotating around the Y axis, then layer a rising spiral over it. Adjust radius, color, count and lifetime per layer. Set the origin in front of you, at the crosshair, at custom coordinates or at your feet. Spawn once (生成) or loop (循环).

| Choose a shape in the 3D gallery | Position layers in the night scene |
| :---: | :---: |
| ![Choose a shape in the 3D gallery](screenshots/night/shapes.png) | ![Position layers in the night scene](screenshots/night/scene.png) |

Combine 14 shapes, 22 particle types and 12 motions. Scenes are saved in `config/particlepanel/scenes/`. Particle panel previews are local to your client.

<a id="quality"></a>

## Workspace and quality

**1.8.0** · Open Appearance (外观) for five themes, opacity, font size and colors. Layout (布局) controls panel placement. Rebind shortcuts from the timeline’s 键位 button.

<a id="appearance"></a>

### Appearance gallery · 1.8.0

Select an image to view the full 1080p screenshot.

**Axiom · Default**

[![Axiom · Default](screenshots/night/preset-axiom.png)](screenshots/night/preset-axiom.png)

Compare the title bars, buttons and selections across four alternative themes with the same night scene, camera and timeline.

| **VS** | **VS Code** |
| :---: | :---: |
| [![VS](screenshots/night/preset-vs.png)](screenshots/night/preset-vs.png) | [![VS Code](screenshots/night/preset-vscode.png)](screenshots/night/preset-vscode.png) |

| **Google** | **Windows Tiles** |
| :---: | :---: |
| [![Google](screenshots/night/preset-google.png)](screenshots/night/preset-google.png) | [![Windows Tiles](screenshots/night/preset-windows-tile.png)](screenshots/night/preset-windows-tile.png) |

<details>
<summary>Customize colors, fonts and layout</summary>

| Axiom · Accent color and opacity | Google · Color picker and palette |
| :---: | :---: |
| [![Axiom · Accent color and opacity](screenshots/night/axiom.png)](screenshots/night/axiom.png) | [![Google · Color picker and palette](screenshots/night/theme.png)](screenshots/night/theme.png) |

| Font family and size | Corner radius · 6 px |
| :---: | :---: |
| [![Font family and size](screenshots/night/fonts.png)](screenshots/night/fonts.png) | [![Corner radius · 6 px](screenshots/night/corners.png)](screenshots/night/corners.png) |

| Layout presets | Floating properties panel |
| :---: | :---: |
| [![Layout presets](screenshots/night/layouts.png)](screenshots/night/layouts.png) | [![Floating properties panel](screenshots/night/floating.png)](screenshots/night/floating.png) |

</details>

### Performance settings · 1.8.1-beta.1

Both editors share Settings (设置). Choose Appearance, Keys or Performance (性能). Release the slider to save locally. The next burst uses your choice.

![Detail and burst smoke](screenshots/night/performance.png)

- The five steps cap regular trail particles per star per game tick at 1–5. Rich (4) is the default. Larger shells gain extra stars based on their spread.
- Burst smoke is off by default, including in older shows. Turn it on to use each shot’s smoke multiplier. Launch smoke stays visible.
- Try Balanced (3) if dense scenes stutter with shaders. The overall tracking cap remains 45,000. Frame rate depends on camera position, resolution, shaders and overlapping bursts.

<a id="export"></a>

## Export and multiplayer

Export the timeline as a command block structure with a stone button. Start with the vanilla `.nbt` format.

1. Choose Export (导出) and the vanilla structure format. In single-player, check that the mod installed the data pack and structure in your world, then run `/reload`.
2. Run the exact `/function particlepanel:<name>` from the exported `command.txt` to test playback. Keep the suffix in the generated name.
3. Run `/place template minecraft:<name>` with the same name and press the button to replay.

**Multiplayer servers** · Install all three mods on the server and each viewer’s client. An admin must enable command blocks, put the data pack ZIP in the server world’s `datapacks/` and the NBT in `generated/minecraft/structure/`, then reload and place the structure.

<details>
<summary>Save locations and exported files</summary>

| Path inside the game instance | Use |
| --- | --- |
| `config/particlepanel/shows/` | Show JSON |
| `config/particlepanel/scenes/` | Scene JSON |
| `config/particlepanel/stash.json` | Stashed show |
| `config/particlepanel/shortcuts.json` | Editing shortcuts |
| `config/particlepanel/firework-quality.txt` | Detail and burst smoke · 1.8.1-beta.1 |
| `config/particlepanel/exports/` | Default export folder for the show, command, instructions, structure and data pack |

You can also export `.litematic` to `schematics/`. Loading the result in Litematica has not been verified.

</details>

<a id="credits"></a>

## Development and credits

Use JDK 25 and Git Bash. Configure dependencies and local paths as described in the [setup guide](HANDOFF.md), then run `./build.sh`. The JAR goes to `dist/`.

[Releases](https://github.com/jiaotianjian67/Particle_Panel/releases) · [1.8.0 benchmarks](docs/optimization/benchmarks.md#b5) · [Quality comparison](docs/optimization/benchmarks.md#b6) · [Version graph](docs/VERSIONS.md) · [Report an issue](https://github.com/jiaotianjian67/Particle_Panel/issues)

- [AnotherColorBlock / ParticleEx](https://github.com/noone89A/AnotherColorBlock) · Required dependency for spawning particles.
- [TianKong-y/DynFirework](https://github.com/TianKong-y/DynFirework) · Inspired the 1.8.x treatment of drag, cooling trails, crossettes and strobes. No separate installation is required.
- [Fabric Loader](https://github.com/FabricMC/fabric-loader) · [Fabric API](https://github.com/FabricMC/fabric)
- Maintainer [jiaotianjian67](https://github.com/jiaotianjian67) · Development assistance from GPT (OpenAI), Antigravity (Google DeepMind)

[GNU GPL-3.0](LICENSE) · An independent project unaffiliated with Mojang Studios or the authors of the mods above.

<a id="star-history"></a>
<details>
<summary>Star History</summary>

[![Star History](https://api.star-history.com/svg?repos=jiaotianjian67/Particle_Panel&type=Date)](https://www.star-history.com/#jiaotianjian67/Particle_Panel&Date)

</details>
