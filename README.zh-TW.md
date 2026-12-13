<div align="center">

<img src="src/main/resources/assets/particlepanel/icon.png" width="76" alt="ParticlePanel" />

# ParticlePanel

[简体中文](README.md) · **繁體中文** · [English](README.en.md) · [日本語](README.ja.md)

**在 Minecraft 裡設計粒子場景，編排一場從升空到落幕的煙火秀。**

634 款煙火預設 · 22 組節慶主題 · 多軌時間軸 · 指令方塊重播

[![Minecraft 26.1.2](https://img.shields.io/badge/Minecraft-26.1.2-34765e)](#download) [![Fabric](https://img.shields.io/badge/Fabric-0.17.0%2B-665785)](#download) [![Downloads](https://img.shields.io/github/downloads/jiaotianjian67/Particle_Panel/total?color=256b9c)](https://github.com/jiaotianjian67/Particle_Panel/releases) [![GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-485466)](LICENSE)

**[下載正式版 1.8.0](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0)**　·　[試用 1.8.1-beta.1](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.1-beta.1)　·　[更新紀錄](https://github.com/jiaotianjian67/Particle_Panel/releases)

<a id="showcase"></a>

![45 發煙火秀，金色尾跡與紅色牡丹在夜空交疊](screenshots/night/skyline.png)

<sub>45 發煙火秀，金色尾跡與紅色牡丹在夜空交疊 · ParticlePanel 1.8.0 · Iris / iterationT 3.2.0 High · 1920 × 1080</sub>

[安裝與版本](#download) · [第一場煙火秀](#quickstart) · [粒子場景](#particles) · [介面與畫質](#quality) · [外觀預覽](#appearance) · [匯出與多人演出](#export) · [開發與致謝](#credits)

</div>

<a id="download"></a>

## 安裝與版本

請在 **Minecraft 26.1.2** 使用 Java 25 與 Fabric Loader 0.17.0 以上版本。將以下三個模組放進同一個遊戲實例的 `mods/` 資料夾，再重新啟動遊戲。

1. [Fabric API](https://github.com/FabricMC/fabric/releases) · `0.153.0+26.1.2`
2. [AnotherColorBlock (ParticleEx)](https://github.com/noone89A/AnotherColorBlock/releases) · `AnotherColorBlock-26.1.2.jar`
3. **ParticlePanel** · 下列兩版擇一安裝。

| 版本 | 用途 |
| --- | --- |
| [1.8.0](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0) | 初次使用建議選正式版。包含連續升空尾跡、3D 圖庫、多軌時間軸與指令方塊匯出。 |
| [1.8.1-beta.1](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.1-beta.1) | 若想讓大型球狀煙火更飽滿、尾跡更細，或想關閉爆炸煙霧，可選用預發行版。 |

> 正式版檔名為 `particlepanel-1.8.0+26.1.2.jar`，可用發行頁的 `SHA256SUMS.txt` 核對。下文皆為遊戲內夜景實拍。光影為選用項目，亮度與光暈會因光影包而異。

<a id="quickstart"></a>

## 第一場煙火秀

輸入 `/fireworks` 開啟編輯器，或按 **P** 後切換到頂端的煙火秀分頁。編輯時世界仍會運作，請先找一片開闊的夜空。

![夜間編輯器，左側預設庫、中央即時煙火、右側單發參數與底部時間軸](screenshots/night/timeline.png)

1. **選第一發**。在左側圖庫試放紅牡丹，加入時間軸。在右側調整開花位置，預覽這一發。
2. **安排節奏**。再加一發金柳，向右拖到牡丹之後。拖曳片段右緣調整長度，按 **Space** 播放或停止。
3. **檢查構圖**。拖曳控制柄移動整發，按住 **Alt** 只移動一個端點，**Ctrl** 以半格吸附。按 **Tab** 隱藏或還原介面。
4. **儲存**。按 **Ctrl+S**。分享 `config/particlepanel/shows/` 裡的 JSON，朋友就能接續編輯。

**剪輯快速鍵**　`Ctrl+C` / `Ctrl+V` 複製與貼上 · `Ctrl+D` 建立副本 · `Delete` 刪除 · `Ctrl+Z` / `Ctrl+Y` 復原與重做

<a id="features"></a>

### 從兩發擴展到整場

| 在圖庫旋轉檢視煙火 | 心形煙火的夜空實拍 |
| :---: | :---: |
| ![在圖庫旋轉檢視煙火](screenshots/night/shells.png) | ![心形煙火的夜空實拍](screenshots/night/heart.png) |

- **造型**。634 款預設包含 194 款一般預設與 22 組節慶主題，每組 20 款。拖曳縮圖可旋轉預覽，按兩下重設。
- **變化**。逐發調整初速、阻力、重力與閃爍，以最多 5 個色彩關鍵影格控制變色。文字煙火最多可輸入 24 個字元。
- **編排**。「AI编排」會在本機依主題、長度、密度與結尾齊射產生時間軸。先產生 30 秒，再把喜歡的幾發移到高潮。

<details>
<summary>依演出效果挑選煙火</summary>

| 想要的畫面 | 編排建議 |
| --- | --- |
| 圓形開場 | 先放牡丹，等輪廓散開後再接一發帶長尾的菊花。 |
| 金色雨幕 | 讓柳樹在高處開花，留幾秒欣賞星點落下。 |
| 清晰圖案 | 讓心形或文字單獨佔一拍，先從觀眾位置確認朝向。 |
| 分層收尾 | 左右交替施放低空噴泉，最後在中央上空接多段爆。 |

</details>

<a id="particles"></a>

## 粒子場景

按 **P** 或輸入 `/ppanel`。先加入一個圓環，設定繞 Y 軸旋轉，再疊上一層上升的螺旋。逐層調整半徑、顏色、數量與壽命。選擇面前、準星、自訂位置或腳下作為原點，再選擇生成一次或循環播放。

| 從 3D 圖庫選擇形狀 | 在夜景中定位組合圖層 |
| :---: | :---: |
| ![從 3D 圖庫選擇形狀](screenshots/night/shapes.png) | ![在夜景中定位組合圖層](screenshots/night/scene.png) |

可搭配 14 種形狀、22 種粒子與 12 種運動方式。場景存於 `config/particlepanel/scenes/`。粒子面板的預覽只有自己看得到。

<a id="quality"></a>

## 介面與畫質

**1.8.0** · 頂端「外觀」可切換五款佈景主題，調整透明度、字級和配色。「佈局」可調整面板位置。可從煙火時間軸的「鍵位」修改快速鍵。

<a id="appearance"></a>

### 外觀預覽 · 1.8.0

點選圖片可查看 1080p 原圖。

**Axiom · 預設**

[![Axiom · 預設](screenshots/night/preset-axiom.png)](screenshots/night/preset-axiom.png)

以下四款主題使用相同的夜景、鏡頭與時間軸，方便比較標題列、按鈕與選取狀態。

| **VS** | **VS Code** |
| :---: | :---: |
| [![VS](screenshots/night/preset-vs.png)](screenshots/night/preset-vs.png) | [![VS Code](screenshots/night/preset-vscode.png)](screenshots/night/preset-vscode.png) |

| **Google** | **Win 磁貼** |
| :---: | :---: |
| [![Google](screenshots/night/preset-google.png)](screenshots/night/preset-google.png) | [![Win 磁貼](screenshots/night/preset-windows-tile.png)](screenshots/night/preset-windows-tile.png) |

<details>
<summary>自訂顏色、字型與版面配置</summary>

| Axiom · 主題色與透明度 | Google · 選色器與配色 |
| :---: | :---: |
| [![Axiom · 主題色與透明度](screenshots/night/axiom.png)](screenshots/night/axiom.png) | [![Google · 選色器與配色](screenshots/night/theme.png)](screenshots/night/theme.png) |

| 字型選擇與字級 | 圓角半徑 · 6 px |
| :---: | :---: |
| [![字型選擇與字級](screenshots/night/fonts.png)](screenshots/night/fonts.png) | [![圓角半徑 · 6 px](screenshots/night/corners.png)](screenshots/night/corners.png) |

| 版面配置管理 | 浮動參數面板 |
| :---: | :---: |
| [![版面配置管理](screenshots/night/layouts.png)](screenshots/night/layouts.png) | [![浮動參數面板](screenshots/night/floating.png)](screenshots/night/floating.png) |

</details>

### 效能設定 · 1.8.1-beta.1

兩個面板共用外觀、鍵位與效能設定。拖曳效能頁的滑桿，放開後儲存，下一次開花時生效。偏好只存於本機。

![細節強度與爆炸煙霧](screenshots/night/performance.png)

- 五段設定分別限制每顆星每個遊戲刻產生的普通尾跡粒子數（1–5）。預設第 4 段「細膩」，大型球狀煙火會依擴散幅度補星。
- 開花煙霧預設關閉，也適用於舊演出。開啟後沿用每發的煙塵倍率。升空尾煙仍會保留。
- 開啟光影時若播放不順，可先試第 3 段「均衡」。全場追蹤上限仍為 45,000，實際幀率取決於視角、解析度、光影和同時開花的數量。

<a id="export"></a>

## 匯出與多人演出

想和朋友一起看，可以將時間軸匯出為附石製按鈕的指令方塊結構。初次使用建議選原版 `.nbt`。

1. 按「匯出」並選原版結構。單人模式會嘗試將資料包與結構寫入目前的存檔。確認匯出訊息後執行 `/reload`。
2. 開啟匯出目錄的 `command.txt`，複製其中的 `/function particlepanel:<名稱>` 試播。請使用檔案中的完整名稱，包含結尾短碼。
3. 用相同名稱執行 `/place template minecraft:<名稱>`，按下結構上的按鈕即可重播。

**多人伺服器** · 伺服器與每位觀眾都要安裝上述三個模組。管理員須啟用指令方塊，把資料包 ZIP 放入伺服器世界的 `datapacks/`，把 NBT 放入 `generated/minecraft/structure/`，再依上方步驟載入。

<details>
<summary>存檔位置與匯出檔案</summary>

| 相對於遊戲實例的路徑 | 用途 |
| --- | --- |
| `config/particlepanel/shows/` | 煙火秀 JSON |
| `config/particlepanel/scenes/` | 粒子場景 JSON |
| `config/particlepanel/stash.json` | 暫存的煙火秀 |
| `config/particlepanel/shortcuts.json` | 剪輯快速鍵 |
| `config/particlepanel/firework-quality.txt` | 細節強度與爆炸煙霧 · 1.8.1-beta.1 |
| `config/particlepanel/exports/` | 預設匯出位置，包含演出、指令、說明、結構與資料包 |

也能匯出 `.litematic` 到 `schematics/`。尚未在 Litematica 中完成載入驗證。

</details>

<a id="credits"></a>

## 開發與致謝

使用 JDK 25 與 Git Bash。請先依[環境說明](HANDOFF.md) 準備相依項目與本機路徑，再執行 `./build.sh`。產物位於 `dist/`。

[版本紀錄](https://github.com/jiaotianjian67/Particle_Panel/releases) · [1.8.0 效能紀錄](docs/optimization/benchmarks.md#b5) · [五段畫質測試](docs/optimization/benchmarks.md#b6) · [版本關係圖](docs/VERSIONS.md) · [回報問題](https://github.com/jiaotianjian67/Particle_Panel/issues)

- [AnotherColorBlock / ParticleEx](https://github.com/noone89A/AnotherColorBlock) · 必要前置，提供粒子生成功能。
- [TianKong-y/DynFirework](https://github.com/TianKong-y/DynFirework) · 1.8.x 煙火物理與視覺設計參考，涵蓋空氣阻力、尾跡冷卻、十字分裂與閃爍。無須另外安裝。
- [Fabric Loader](https://github.com/FabricMC/fabric-loader) · [Fabric API](https://github.com/FabricMC/fabric)
- 維護者 [jiaotianjian67](https://github.com/jiaotianjian67) · 開發協作 GPT (OpenAI), Antigravity (Google DeepMind)

[GNU GPL-3.0](LICENSE) · 本專案獨立開發，與 Mojang Studios 及上述模組作者無隸屬關係。

<a id="star-history"></a>
<details>
<summary>Star History</summary>

[![Star History](https://api.star-history.com/svg?repos=jiaotianjian67/Particle_Panel&type=Date)](https://www.star-history.com/#jiaotianjian67/Particle_Panel&Date)

</details>
