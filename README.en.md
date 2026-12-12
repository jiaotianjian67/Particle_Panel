<div align="center">

<img src="src/main/resources/assets/particlepanel/icon.png" width="96" alt="ParticlePanel Icon" />

# 🎆 ParticlePanel · Particle Panel & Fireworks Show

**An in-game particle preset panel & 634-preset realistic fireworks show editor for Minecraft 26.1.2 (Fabric)**  
*Built as a client & server extension for [AnotherColorBlock (ParticleEx)](https://github.com/noone89A/AnotherColorBlock).*

<p>
  <a href="README.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文</a> · <strong>English</strong> · <a href="README.ja.md">日本語</a>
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

[📥 Download & Install](#download) · [🖼️ Showcase](#showcase) · [✨ Features](#features) · [🚀 Quick Start](#quickstart) · [🧱 Command Block Export](#export) · [📦 Prerequisite & Credits](#credits) · [📈 Star History](#star-history)

<br />

<img src="screenshots/fireworks_show.png" width="820" alt="ParticlePanel Fireworks Launch and Burst Preview" />

</div>

---

<a id="download"></a>

## 📥 Download & Install

> [!IMPORTANT]
> ParticlePanel is an addon mod for **[AnotherColorBlock (ParticleEx)](https://github.com/noone89A/AnotherColorBlock)**. Both **AnotherColorBlock** and **Fabric API** are strictly required; Fabric will refuse to launch if the prerequisite mod is missing.

### 📦 Latest Release

- **GitHub Releases**: 👉 **[ParticlePanel Releases (Latest: v1.8.0+26.1.2)](https://github.com/jiaotianjian67/particlepanel/releases/latest)**
- Each release provides:
  - `particlepanel-<version>+26.1.2.jar` — Universal mod jar (client + server)
  - `SHA256SUMS.txt` — Checksum file

### 🧩 Requirements

| Dependency | Version | Notes / Link |
| --- | --- | --- |
| **Minecraft** | `26.1.2` (`>=26.1 <26.2`) | Java 25 (launcher-bundled `java-runtime-epsilon` works) |
| **Fabric Loader** | `>=0.17.0` | Verified on `0.19.3` |
| **Fabric API** | `0.153.0+26.1.2` | [FabricMC/fabric](https://github.com/FabricMC/fabric) |
| **AnotherColorBlock (`particleex`)** | `26.1.2` (`>=1.0.0`) | **Required prerequisite**: [noone89A/AnotherColorBlock](https://github.com/noone89A/AnotherColorBlock) ([Releases](https://github.com/noone89A/AnotherColorBlock/releases)) |

### 🔧 Installation & Deployment

1. Place these three jars into your `mods/` folder:
   - `AnotherColorBlock-26.1.2.jar`
   - `fabric-api-0.153.0+26.1.2.jar`
   - `particlepanel-1.8.0+26.1.2.jar` (from [Releases](https://github.com/jiaotianjian67/particlepanel/releases/latest))
2. **Singleplayer**: Launch the Minecraft `26.1.2` Fabric client directly.
3. **Multiplayer Server Show Playback** (`environment: "*"`):
   - Client-side particle previews work when installed on the client only.
   - To use **Command Block Export + Button Replay** in multiplayer, install both **ParticlePanel** and **AnotherColorBlock** on the **server and every viewing client** (vanilla clients cannot render the particles).

---

<a id="showcase"></a>

## 🖼️ Showcase

| 🎆 Fireworks Show Editor (Thumbnails + Timeline) | 🎇 Ascent Trails & Burst Show |
| :---: | :---: |
| ![Fireworks Show Editor](screenshots/fireworks_ui.png) | ![Fireworks Show](screenshots/fireworks_show.png) |

| ✍️ Custom & CJK Text Fireworks | 🎨 Color Keyframes & Picker |
| :---: | :---: |
| ![Text Fireworks](screenshots/fireworks_text.png) | ![Color Picker](screenshots/fireworks_picker.png) |

| 🤖 AI Show Choreographer | 🏮 22 Festival Preset Packs |
| :---: | :---: |
| ![AI Choreographer](screenshots/fireworks_ai.png) | ![Festival Packs](screenshots/fireworks_festival.png) |

| 🧱 Command Block / Datapack Export | ⏱️ Draggable Clip Timeline |
| :---: | :---: |
| ![Command Block Export](screenshots/fireworks_export.png) | ![Timeline](screenshots/fireworks_timeline.png) |

<details>
<summary>📸 More Screenshots (Particle Panel / 44 Classic Shells / Interactive Guide / Scene Showcase)</summary>

| 🎛️ Particle Preset Panel | ✨ Particle Scene Showcase |
| :---: | :---: |
| ![Particle Panel](screenshots/panel.png) | ![Scene Showcase](screenshots/showcase.png) |

| 🎇 44 Classic Shells Gallery | 🧭 5-Step Highlighted Guide |
| :---: | :---: |
| ![Shells Gallery](screenshots/fireworks_gallery.png) | ![Interactive Guide](screenshots/fireworks_guide.png) |

</details>

---

<a id="features"></a>

## ✨ Features

### 0. 🖥️ Axiom-Style 3D Viewport Workspace & Theme Engine (`v1.7.1`)
- **Edge-Docked Live Viewport**: Left preset library, right inspector, bottom timeline/layers dock, and a 100% transparent live 3D world in the center; Particle Panel & Fireworks Show share one smooth viewport across parallel top tabs, with `Tab` to hide all HUDs/held items/block outlines and multi-layer `P` toggle-close from any modal sub-page.
- **Free Editor Camera & Matte 3D Gizmos**: Launches directly from exact player eye position (`eyeDist=0.00`, Voxy LOD-safe) with Orbit/Pan/Fly/Focus/Modal Grab controls and interactive parabolic firework editing (move Launch & Burst together by default, hold `Alt` for single endpoint, `Ctrl` for `0.5`-block snap).
- **5 Customizable Themes & Analytical SDF Corners**: `Axiom` (default), `VS`, `VS Code`, `Google`, and `Win Tile` with opacity/radius/font-size (`100%` baseline) sliders, a live **2D HSV picker**, 4× oversampled concentric SDF rounded corners, and a zero-flicker Unicode HiDPI font engine (36-font dropdown drawer + optical vertical centering).
- **Real-Time Interactive 3D Galleries**: Both Particle and Firework libraries feature interactive 3D preset galleries with left-drag 3D orbit, double-click reset, live mini 3D axis gizmo, auditioning, and one-click add.

### 1. 🎆 Fireworks Show Editor (634 Presets)
- **Massive Preset Library**: **59 shell families** × 2–5 palettes (**194 regular presets**) + **22 festivals** × 20 themed presets (**440 festival presets**) = **634 presets total**.
- **v1.6.0 Visual Overhaul**:
  - Full-brightness `vivid` palettes, near-zero main star decay (`0.9995`), and a 55% minimum twinkle floor so stars never flash pitch black;
  - Deterministic Perlin-style noise perturbs per-star velocity, color, and text dot-matrices to eliminate stiff grid artifacts;
  - Slight-arc surface (`w = u * 0.16`) for flat pattern shells instead of triple-stacked layers, plus per-particle radial velocity jitter.
- **Realistic Ballistics**: Vector initial velocity + air drag + gravity + core flash + lingering smoke clouds + burning debris with wind drift; flat pattern shells auto-rotate toward the viewer; 6 per-shot effect multipliers (`gravity`, `twinkle`, `trail`, `debris`, `smoke`, `glitter`).
- **Text Fireworks**: Rasterizes up to 24 characters (CJK & Latin) via AWT fonts (gracefully falls back to a ring if CJK system fonts are unavailable).
- **Color Keyframes & Picker**: Up to 5 smooth-interpolated color keyframes per shot with RGB sliders, HEX input, and a 16-color quick palette.
- **Multi-Track Timeline**: Auto-staggered tracks, duration labels (`Duration Xs`), drag to move time, drag right edge to resize duration (0.5s–40s), mouse-wheel pan, `-`/`+` zoom, plus auto-stash on finish / manual stash / quick restore.

### 2. 🎛️ Particle Preset Panel (14 Shapes × 22 Particles × 12 Motions)
- Stack unlimited geometric layers with real-time editing of particle type, solid/gradient/rainbow coloring, opacity, radius, count, jitter, thickness, motion speed/amount, life, delay, and offsets.
- Supports `In Front` / `Crosshair` / `Manual` / `Feet` origin modes and looping playback; saves scenes to `config/particlepanel/scenes/<name>.json`.

### 3. 🤖 AI Choreographer & Interactive Guide
- **AI Show Generator**: Configure total duration (10s–10min), 6 themes, 22 festival pools, density, scale, pattern ratio, and grand finale; automatically checks 3D separation (`>30` blocks within ±160 ticks) and randomizes shot timing, duration, launch toggle, and spread.
- **Onboarding & UX**: Automatic **5-step highlighted interactive guide** on first open + **10-page full manual**; draggable scrollbars for library, inspector, and timeline; customizable editing shortcuts.

<details>
<summary>📚 Reference Tables (14 Panel Shapes / 12 Motions / 59 Firework Families / Ballistics Formulas)</summary>

#### Particle Panel: 14 Shape Presets & 12 Motions
- **Shapes**: Sphere (Fibonacci), Ring, Double Helix, Heart, 5-Point Star, Galaxy (4 spiral arms), Firework Burst, Snowflake (6-way branched), DNA Double Helix, Cube (12 edges), Sine Wave Grid, Tornado Cone, Vortex Disc, Planetary Orbits (3 tilted rings).
- **Motions**: `Static`, `Spin Y`, `Spin Z`, `Expand`, `Contract`, `Rise`, `Fall`, `Spiral Rise`, `Wave`, `Rainbow Cycle`, `Twinkle`, `Tilted Orbit`.

#### Firework Families (59 Families / 634 Presets)
| Category | Families |
| --- | --- |
| **Sphere** | Peony, Chrysanthemum, Willow, Silver Crown, Nebula, Bees, Dandelion, Strobe, Crackle, Color Change, Jellyfish, Crossette, Horsetail, Glitter, Swarm |
| **Ring** | Pistil Ring, Ring, Double Ring, Triple Ring, Saturn, Tilted Ring |
| **Pattern** | Heart, Star5, Star6, Cross, X-Cross, Snowflake, Smiley, Butterfly, Rose, Lotus, Cube, Galaxy, Spiral, Diamond, Triangle, Music Note, Ghost |
| **Effect** | Palm, Waterfall, Peacock, Fan, Pinwheel, Wave, Tornado, Fish, Parachute, Serpent |
| **Combo** | Ball in Ball, Double Break, Triple Break, Multi-Break |
| **Ground** | Volcano, Fountain, Mine |
| **Rocket** | Comet, Meteor, Rocket |
| **Text** | LOVE, 2026, Hello, Happy New Year, Custom (up to 24 chars) |
| **Festival (×22)** | 20 exclusive presets per festival (440 total), switchable via `< Festival >` |

#### Ballistics Expressions (Variables: `x y z t cr cg cb alpha vx vy vz dx dy dz ddis cx cy cz`)
| Parameter | Expression / Behavior | Typical Default |
| --- | --- | --- |
| Main Star Velocity | `vx = K·dx·D^t` | `K=3.0`, `D=0.72` |
| Gravity | `vy -= G·t` | Normal `0.0008`, Willow `0.0032`, Palm `0.0030` |
| Brightness Decay | `cr/cg/cb *= C` | Near-zero star decay (`0.9995`) |
| Alpha Fade | `alpha = max(0, 1 - t/L)` | `L` = particle lifetime |
| Twinkle | `(b + (1-b)·|sin(t·f)|)` | 55% minimum brightness floor |
| Smoke / Debris | Slow rising smoke + heavy wind-drifted debris | Per-shot multipliers in `EffectParams` |

</details>

---

<a id="quickstart"></a>

## 🚀 Quick Start

| Feature | Key / Command |
| --- | --- |
| Particle Panel | Press **P** (rebindable) or run `/ppanel` |
| Fireworks Show Editor | Click **烟花秀 (Fireworks)** in the panel or run `/fireworks` |

### Recommended Show Workflow
1. Pick shells from the left library (thumbnails preview the final burst shape).
2. Drag clips on the timeline to schedule timing, drag the right edge to adjust duration, or tweak offsets/spread on the right panel.
3. Use **Preview Shot** to inspect single shells and **Play** for the full show (with optional loop).
4. Save to `config/particlepanel/shows/<name>.json`, or let **AI Choreograph** generate a baseline show to refine.

> **Default Shortcuts** (customizable in the **Shortcuts / 键位** dialog):  
> `Delete` delete shot · `Ctrl+C` / `Ctrl+V` copy/paste · `Ctrl+D` duplicate · `Ctrl+S` save · `Ctrl+Z` / `Ctrl+Y` undo/redo · `Space` play/stop

---

<a id="export"></a>

## 🧱 Command Block Export & Multiplayer Replay

Click **Export (导出)** at the bottom of the Fireworks Show Editor to turn any show into a one-button structure:

1. Choose **Vanilla Structure `.nbt`** or **Litematica `.litematic`** (with a directory browse picker).
2. ParticlePanel packages the show into a datapack function `particlepanel:<safe_name>` and copies the short command `/function particlepanel:<safe_name>` to your clipboard:
   - In singleplayer, the datapack zip is written to `saves/<world>/datapacks/` — run **`/reload`** in-game to activate it;
   - Vanilla structures are written to `generated/minecraft/structure/`, and Litematica files to `schematics/`.
3. Run `/place template minecraft:<safe_name>` (or load via Structure Block) to spawn the **base + command block + stone button**.
4. Press the button: the command block runs `/ppanelplay <base64>` and the server broadcasts the entire show via `ShowPayload` to all connected clients running ParticlePanel + AnotherColorBlock.

### ⚠️ Notes & Limits
- Recommended max `6,000` particles per Particle Panel scene; `Runner` enforces `MAX_TRACKED = 45000` and `MAX_SPAWN_PER_TICK = 3600`.
- The world does **not** pause while the UI is open — test in a safe open area facing the sky.
- Supports Minecraft `26.1.x` only. `.litematic` export is NBT-validated but unverified in a live Litematica mod instance; prefer vanilla `.nbt` first.
- UI strings inside the mod are currently in Simplified Chinese (with English/Chinese identifiers for presets & particles).

---

## 📋 Changelog

- **v1.8.0**: **Realistic Firework Physics & End-to-End Performance Overhaul** — Rebuilt pyrotechnic ballistics inspired by [DynFirework](https://github.com/TianKong-y/DynFirework) (quadratic air drag, blackbody cooling, multi-break/crossette/crackle/strobe physics & synced 3D gallery previews), fullbright night rendering paired with crisp, vivid no-bloom Iris shader colors; added retained offscreen UI frame caching (>1,400 FPS idle), batched UI primitives, `ParticleVertexBatch` layer vertex packing, persistent star heads & arc-length/area-preserving LOD trails, continuous mortar ascent trails, `O(N)` single-pass particle queue compaction, zero-alloc air-section fast paths, and zero-alloc particle extraction — reaching **214.3 FPS** (no shaders) and **135.2 FPS** (Iris `iterationT+3.2.0`) at 1080p 45-shot replay (see [Optimization Report](docs/OPTIMIZATION_v1.8.0-beta.5.md)).

- **v1.7.2**: **Workspace Layout, Timeline & Motion Polish** — Adds draggable/resizable edge-docked panels with overlap-free snap previews and up to 5 saved layout presets; concentric corner radii, micro-interaction animations, analytical SDF anti-aliased disclosure arrows, and collapsible multi-level inspector sections; logarithmic viewport camera speed slider with direct numeric input, theme-matched tooltips with live rebindable keybind badges, exponentially smoothed wheel scrolling, dual-scroll firework timeline with redesigned rounded clips & zoom slider, and responsive horizontal-stretch 3D gallery reflow with critically damped S-curve card animations.
- **v1.7.1**: **Visual Polish & UI/Motion Overhaul** — Introduces an Axiom-style edge-docked 3D viewport workspace, detached Voxy-safe free camera, matte 3D XYZ gizmos & parabolic launch/burst editing; 5 customizable themes (`Axiom` default / `VS` / `VS Code` / `Google` / `Win Tile`), opacity/radius/font-size sliders & 2D HSV picker; 4× oversampled SDF concentric corners, zero-flicker Unicode HiDPI font engine (36-font drawer + optical centering), real-time interactive 3D Particle & Firework galleries, full HUD/held-item hiding, and multi-layer `P` close.
- **v1.6.0**: Full-brightness palettes with near-zero star decay and 55% twinkle floor; Perlin noise on star velocity/color and text dot-matrices; slight-arc flat patterns; randomized AI show shot parameters; file-chooser browse button for export path; fixed `Shot.copy()` copying `effects`.

<details>
<summary>📜 Earlier Releases (1.5.0 – 1.0.0)</summary>

- **1.5.0**: Default scale 3, compact launch trails with fuse sparks, AI same-window collision avoidance, 3-pane draggable scrollbars & routed mouse wheel, rebindable shortcuts, 5-step interactive guide, datapack `/function` export.
- **1.4.0**: Added 14 realistic shell families (42 presets) + 22 festivals × 20 presets (634 total), 6 per-shot effect multipliers, 10-page manual, AI choreographer, `.nbt` & `.litematic` export.
- **1.3.0**: 1.35× larger bursts, smoke clouds, burning debris with wind drift, 3-stage rocket ascent, stash/restore, server broadcast `/ppanelplay`.
- **1.2.0**: Physics overhaul (vector velocity, drag, gravity, decay, twinkle/embers), text fireworks, thumbnails, draggable timeline, color keyframes & picker.
- **1.1.0**: Introduced Fireworks Show Editor & `/fireworks`.
- **1.0.0**: Initial Particle Preset Panel (14 shapes, multi-layer scenes, JSON save/load).

</details>

---

## 🛠️ Developer & Offline Build

This project uses an **offline `javac` build** (Java 25 + local Minecraft `26.1.2` client jar, no Gradle). See:

- 📘 Full Developer Handoff: [HANDOFF.md](HANDOFF.md)
- 📌 Agent & Contributor Checklist: [AGENTS.md](AGENTS.md)

```bash
# Build in Git Bash (outputs to dist/)
./build.sh

# Run regression autotest (expects [AUTOTEST] fw validate -> ok=634 bad=0 total=634)
python make_launcher.py TestWorld "-Dparticlepanel.autotest=both"
cmd //c test/run.bat
```

<details>
<summary>📂 Source Layout (42 Java files)</summary>

```text
src/main/java/com/particlepanel/
├─ ParticlePanelMain.java         # Common entrypoint: ShowPayload & /ppanelplay
├─ ParticlePanelClient.java       # Client entrypoint: keybind, /ppanel, /fireworks, ticks
├─ net/ShowPayload.java           # Server -> Client show payload
├─ panel/                         # Data models, 634 presets, ballistics, AI, NBT/datapack export
├─ ui/                            # Panel/Firework/Tutorial screens, color picker, shortcuts
└─ dev/DevAutoTest.java           # Inert unless -Dparticlepanel.autotest=... is passed
```

</details>

---

<a id="credits"></a>

## 📦 Prerequisite Mod & Credits

- **Required Prerequisite Mod**: [**AnotherColorBlock (`particleex`)**](https://github.com/noone89A/AnotherColorBlock) (by `noone89`, community-maintained edition of the CC0 mod *AnotherColorBlock*, licensed under **GNU GPL-3.0**)  
  ParticlePanel is not a standalone particle engine — all particle spawning builds directly upon `AnotherColorBlock`'s `ParticleUtil` without bundling upstream source code. Download a matching version from [noone89A/AnotherColorBlock Releases](https://github.com/noone89A/AnotherColorBlock/releases).
- **Pyrotechnic Physics Reference**: [**TianKong-y/DynFirework**](https://github.com/TianKong-y/DynFirework) (licensed under **GNU GPL-3.0**)
  The realistic pyrotechnic dynamics in the `1.8.x` series (quadratic aerodynamic drag, terminal-velocity gravity droop, incandescent blackbody ember cooling trails, Crossette splits, Crackle & Strobe behaviors) draw design inspiration from the open-source `DynFirework` project, implemented cleanly in native Java. Many thanks to its author for the inspiring open-source work.
- **Modding Framework**: [Fabric Loader](https://github.com/FabricMC/fabric-loader) & [Fabric API](https://github.com/FabricMC/fabric)
- **License**: Released under **[GNU GPL-3.0](LICENSE)**, fully compatible with `AnotherColorBlock` and `DynFirework`'s GPL-3.0 licenses. Not affiliated with `noone89`, the `DynFirework` author, the original CC0 author, or Mojang Studios.

### 🤝 Contributors

- **[jiaotianjian67](https://github.com/jiaotianjian67)** — Project Creator & Maintainer
- **GPT (OpenAI)** — AI Contributor (early architecture, firework system, and core implementation)
- **Antigravity (Google DeepMind)** — AI Contributor (1.7.x visual & UI/motion overhaul, testing, and release engineering)

---

<a id="star-history"></a>

## 📈 Project Growth · Star History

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
