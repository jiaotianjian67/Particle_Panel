<div align="center">

<img src="src/main/resources/assets/particlepanel/icon.png" width="96" alt="ParticlePanel Icon" />

# 🎆 ParticlePanel · 粒子面板 & 煙火秀

**為 Minecraft 26.1.2（Fabric）打造的遊戲內粒子預設面板 & 634 預設擬真煙火秀編輯器**  
*An in-game particle preset panel & 634-preset fireworks show editor for Minecraft 26.1.2 (Fabric), powered by [AnotherColorBlock (ParticleEx)](https://github.com/noone89A/AnotherColorBlock).*

<p>
  <a href="README.md">简体中文</a> · <strong>繁體中文</strong> · <a href="README.en.md">English</a> · <a href="README.ja.md">日本語</a>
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

[📥 下載與安裝](#download) · [🖼️ 效果預覽](#showcase) · [✨ 核心特色](#features) · [🚀 快速上手](#quickstart) · [🧱 指令方塊復刻](#export) · [📦 前置關聯](#credits) · [📈 專案成長](#star-history)

<br />

<img src="screenshots/fireworks_show.png" width="820" alt="ParticlePanel 煙火秀升空與爆炸預覽" />

</div>

---

<a id="download"></a>

## 📥 下載與安裝

> [!IMPORTANT]
> 本模組是 **[AnotherColorBlock（ParticleEx）](https://github.com/noone89A/AnotherColorBlock)** 的擴充模組，**必須同時安裝前置模組與 Fabric API** 才能運行；若缺少前置模組，Fabric 會拒絕載入以避免半載入異常。

### 📦 最新版本下載

- **GitHub Releases 下載頁**：👉 **[ParticlePanel Releases（最新正式版 v1.8.0+26.1.2）](https://github.com/jiaotianjian67/particlepanel/releases/latest)**
- 每次發佈提供以下檔案：
  - `particlepanel-<版本>+26.1.2.jar` — 模組本體（客戶端 + 伺服器端通用）
  - `SHA256SUMS.txt` — 校驗和檔案

### 🧩 執行環境與依賴對照表

| 依賴項目 | 要求版本 | 說明 / 取得位址 |
| --- | --- | --- |
| **Minecraft** | `26.1.2`（`>=26.1 <26.2`） | 需要 Java 25（啟動器內建 `java-runtime-epsilon` 即可） |
| **Fabric Loader** | `>=0.17.0` | 已在 `0.19.3` 上完成回歸驗證 |
| **Fabric API** | `0.153.0+26.1.2` | [FabricMC/fabric](https://github.com/FabricMC/fabric) |
| **AnotherColorBlock (`particleex`)** | `26.1.2`（`>=1.0.0`） | **必需前置**：[noone89A/AnotherColorBlock](https://github.com/noone89A/AnotherColorBlock)（[Releases](https://github.com/noone89A/AnotherColorBlock/releases)） |

### 🔧 安裝與部署方式

1. 下載並放入 `mods/` 目錄：
   - `AnotherColorBlock-26.1.2.jar`
   - `fabric-api-0.153.0+26.1.2.jar`
   - `particlepanel-1.8.0+26.1.2.jar`（來自本倉庫 [Releases](https://github.com/jiaotianjian67/particlepanel/releases/latest)）
2. **單人遊玩**：直接啟動 Minecraft `26.1.2` Fabric 客戶端即可。
3. **多人伺服器復刻**（`environment: "*"`）：
   - 僅自己預覽粒子：只裝客戶端即可；
   - 使用「指令方塊匯出 + 按鈕全服復刻演出」：**伺服器與所有觀看演出的客戶端**都需要安裝 ParticlePanel + AnotherColorBlock（純原版客戶端看不到粒子）。

---

<a id="showcase"></a>

## 🖼️ 效果預覽

| 🎆 煙火秀編輯器（縮圖庫 + 多軌時間軸） | 🎇 升空尾跡與爆炸演出 |
| :---: | :---: |
| ![煙火秀編輯器](screenshots/fireworks_ui.png) | ![煙火演出](screenshots/fireworks_show.png) |

| ✍️ 中文 / 自訂文字煙火 | 🎨 色彩關鍵影格與取色器 |
| :---: | :---: |
| ![文字煙火](screenshots/fireworks_text.png) | ![取色器](screenshots/fireworks_picker.png) |

| 🤖 AI 一鍵編排 | 🏮 22 個節日專屬範本 |
| :---: | :---: |
| ![AI 編排](screenshots/fireworks_ai.png) | ![節日範本](screenshots/fireworks_festival.png) |

| 🧱 指令方塊 / 資料包匯出 | ⏱️ 時間軸（時長標籤與拖曳編輯） |
| :---: | :---: |
| ![指令方塊匯出](screenshots/fireworks_export.png) | ![時間軸](screenshots/fireworks_timeline.png) |

<details>
<summary>📸 查看更多截圖（粒子面板 / 44 種煙火一覽 / 互動引導 / 粒子場景）</summary>

| 🎛️ 粒子預設面板 | ✨ 粒子場景展示 |
| :---: | :---: |
| ![粒子面板](screenshots/panel.png) | ![粒子場景展示](screenshots/showcase.png) |

| 🎇 44 種經典煙火一覽 | 🧭 5 步驟互動式高亮引導 |
| :---: | :---: |
| ![煙火一覽](screenshots/fireworks_gallery.png) | ![互動引導](screenshots/fireworks_guide.png) |

</details>

---

<a id="features"></a>

## ✨ 核心特色

### 0. 🖥️ Axiom 風格 3D 視口工作區 & 主題動效體系（`v1.7.1`）
- **四邊停靠即時視口**：左素材庫、右參數面板、下時間軸、中央 100% 透明即時 3D 遊戲世界，粒子面板與煙火秀在頂部標籤欄並列共用同一視口，支援 `Tab` 隱藏全 UI / 手持物品 / 第三方 HUD（退出完整還原）及任意子介面按開啟鍵（預設 `P`）一鍵退出。
- **自由編輯器相機 & 啞光 3D Gizmo**：從玩家目前眼位零跳變接管相機（相容 Voxy 等遠景 LOD），支援 Orbit/Pan/Fly/Focus/Modal Grab 與煙火發射/爆炸點拋物線編輯（預設移動整體、`Alt` 單點、`Ctrl` 0.5 格吸附）。
- **5 套自訂主題 & SDF 抗鋸齒圓角**：內建 `Axiom`（預設）、`VS`、`VS Code`、`Google`、`Win磁貼` 主題，支援透明度/圓角/字號（`100%` 基準）滑桿與右側 2D HSV 取色器；採用 4× 超取樣解析 SDF 同心圓角與零閃爍 Unicode 碼點高清字體引擎（36 項字體下拉抽屜 + 墨跡光學置中）。
- **即時 3D 互動預設圖庫**：粒子系統與煙火秀雙圖庫支援左鍵拖曳 3D 旋轉視角、雙擊重設、即時 3D 迷你座標軸、試放預覽與一鍵加入。

### 1. 🎆 煙火秀編輯器（634 個預設）
- **龐大預設庫**：**59 個煙火家族** × 2~5 種配色 = **194 個常規預設**，外加 **22 個節日** × 20 個節日專屬預設 = **440 個節日預設**，總計 **634 個預設**。
- **v1.6.0 視覺升級**：
  - 同色系全亮配色（`vivid` 提亮）、主星亮度幾乎不衰減、閃爍最低保留 55% 不閃黑；
  - 柏林雜訊擾動每顆星點的速度、色彩與文字點陣，降低機械網格感；
  - 平面圖案採用輕微弧面替代三層疊厚，放射狀散開每粒擁有獨立速度擾動。
- **擬真物理引擎**：向量初速度 + 空氣阻尼 + 重力加速度 + 爆心閃光 + 煙塵雲 + 燃燒墜落物與風漂移；平面圖案依玩家朝向自動旋轉；支援 6 項逐鏡物理倍率（重力 / 閃爍 / 尾焰 / 碎屑 / 煙塵 / 金粉）。
- **文字煙火**：支援中英文/數字（最多 24 字），透過 AWT 字體柵格化為點陣（自動匹配中文字體，缺字體時退化為環形）。
- **色彩關鍵影格 & 取色器**：每發可新增最多 5 個色彩關鍵影格，沿壽命平滑內插，內建 R/G/B 漸層條、HEX 輸入與 16 色快捷面板。
- **多軌時間軸**：自動錯開軌道、顯示「時長 X 秒」標籤、左鍵拖曳改時間、拖右邊緣改時長（0.5s~40s）、滾輪平移、`-`/`+` 縮放，支援播放結束自動暫存 / 手動暫存 / 快速回滾恢復。

### 2. 🎛️ 粒子預設面板（14 種幾何 × 22 種粒子 × 12 種運動）
- 一鍵疊加多個幾何圖層，即時調整粒子類型、單色/漸層/彩虹模式、透明度、半徑、粒子數、抖動、厚度、運動強度、壽命、延遲與偏移。
- 支援 `面前` / `準星` / `自訂` / `腳下` 原點與循環生成，場景儲存至 `config/particlepanel/scenes/<名字>.json`。

### 3. 🤖 AI 編排與互動式引導
- **AI 編排**：設定總時長（10 秒 ~ 10 分鐘）、6 大主題（浪漫 / 震撼 / 喜慶 / 夢幻 / 科技 / 自然）、22 個節日池、密度、規模、圖案占比與結尾齊射，自動檢測同時段 3D 距離避讓，隨機每發時間、時長、升空與散布。
- **互動引導**：首次開啟煙火秀自動開始 **5 步驟高亮互動引導**；面板「幫助」可開啟 **10 頁完整參考說明**；左/右/下三區均配備可拖曳捲軸與完整剪輯快捷鍵（可自訂重綁）。

<details>
<summary>📚 展開參考明細（14 種面板預設 / 12 種運動 / 59 個煙火家族 / 物理參數表）</summary>

#### 粒子面板：14 種形狀預設與 12 種運動方式
- **形狀預設**：球體（費波那契球面）、圓環、雙螺旋、心形、五角星、銀河（四旋臂）、煙火、雪花（六向分岔）、DNA 雙螺旋、立方體（12 條稜）、波浪網格、龍捲風、漩渦、行星軌道（三傾角軌道環）。
- **運動方式**：`靜止`、`繞Y軸旋轉`、`繞Z軸旋轉`、`向外擴散`、`向內收縮`、`上升`、`下落`、`螺旋上升`、`波浪起伏`、`彩虹循環`、`閃爍`、`傾斜環繞`。

#### 煙火家族分類（59 家族 / 634 預設）
| 分類 | 包含煙火家族 |
| --- | --- |
| **球形** | 牡丹、菊花、柳樹、銀冠、星雲、蜂群、蒲公英、閃爍、爆裂、變色、水母、十字裂變、馬尾、金粉、群星 |
| **環形** | 環蕊、圓環、雙環、三環、土星、斜環 |
| **圖案** | 心形、五角星、六角星、十字、交叉、雪花、笑臉、蝴蝶、玫瑰、蓮花、立方、銀河、螺旋、菱形、三角、音符、幽靈 |
| **特效** | 椰樹、瀑布、孔雀、扇面、風車、波浪、龍捲、魚群、降落傘、銀蛇 |
| **組合** | 球中球、雙層爆、三層爆、多級爆 |
| **地面** | 火山、噴泉、地面禮花 |
| **火箭** | 彗星、流星、火箭 |
| **文字** | LOVE、2026、你好、新年快樂、自訂（最多 24 字） |
| **節日（×22）** | 每個節日 20 個專屬預設（共 440 個），可在庫頂部 `< 節日名 >` 切換 |

#### 擬真物理參數對照（運算式變數：`x y z t cr cg cb alpha vx vy vz dx dy dz ddis cx cy cz`）
| 項 | 運算式 / 說明 | 預設值參考 |
| --- | --- | --- |
| 主星速度 | `vx = K·dx·D^t` | `K=3.0`, `D=0.72` |
| 重力加速度 | `vy -= G·t` | 普通 `0.0008`，柳樹 `0.0032`，椰樹 `0.0030` |
| 亮度衰減 | `cr/cg/cb *= C` | 主星幾乎不衰減（`0.9995`） |
| 透明度 | `alpha = max(0, 1 - t/L)` | `L` = 粒子壽命 |
| 閃爍 | `(b + (1-b)·|sin(t·f)|)` | 最低保留 55% 亮度 |
| 煙塵 / 墜落物 | 慢速上浮煙塵 + 大重力長壽命風漂移碎屑 | 逐發倍率可在 `EffectParams` 調節 |

</details>

---

<a id="quickstart"></a>

## 🚀 快速上手

| 開啟方式 | 按鍵 / 指令 |
| --- | --- |
| 粒子面板 | 按 **P** 鍵（可在按鍵設定修改）或輸入 `/ppanel` |
| 煙火秀編輯器 | 粒子面板底部「**烟花秀**」按鈕，或輸入 `/fireworks` |

### 推薦製作流程
1. 在左側煙火庫挑選預設點進時間軸（縮圖直覺展示爆開形態）；
2. 在底部時間軸左右拖曳排時間、拖右邊緣改時長，或在右側微調偏移 / 隨機散布；
3. 點「**预览这一发**」檢查單發效果，或「**播放**」預覽整場（支援循環）；
4. 滿意後「**保存**」為 `config/particlepanel/shows/<名字>.json`，也可用「**AI编排**」先產生底稿再精修。

> **預設快捷鍵**（可在編輯器「键位」彈窗逐項自訂）：  
> `Delete` 刪除選中鏡頭 · `Ctrl+C` / `Ctrl+V` 複製貼上 · `Ctrl+D` 再製 · `Ctrl+S` 儲存 · `Ctrl+Z` / `Ctrl+Y` 復原/重做 · `Space` 播放/停止

---

<a id="export"></a>

## 🧱 指令方塊匯出與多人復刻

點擊煙火秀底部「**导出**」，即可把整場演出打包為可一鍵按按鈕觸發的方塊結構：

1. 選擇結構格式：**原版結構 `.nbt`** 或 **Litematica 投影 `.litematic`**（支援瀏覽選擇匯出目錄）；
2. 模組自動產生資料包函式 `particlepanel:<結構名>`，並把短指令 `/function particlepanel:<結構名>` 複製到剪貼簿；
   - 單機自動寫入 `saves/<世界>/datapacks/`，在遊戲內執行 **`/reload`** 生效；
   - 原版結構寫入 `generated/minecraft/structure/`，投影寫入 `schematics/`；
3. 執行 `/place template minecraft:<結構名>`（或用結構方塊載入）放置 **底座 + 指令方塊 + 石質按鈕**；
4. 按下按鈕後，指令方塊呼叫 `/ppanelplay <base64>`，伺服器透過網路封包將整場演出廣播給所有安裝了 ParticlePanel + AnotherColorBlock 的客戶端完整復刻。

### ⚠️ 效能與注意事項
- 粒子面板單場景建議不超過 `6000` 粒子；`Runner` 內建總上限 `MAX_TRACKED = 45000`、`MAX_SPAWN_PER_TICK = 3600`。
- 開啟編輯器介面時世界不會暫停，請注意周圍安全並站在開闊處面向天空播放。
- 僅支援 Minecraft `26.1.x`；Litematica `.litematic` 匯出尚未在真實 Litematica 執行環境中載入實測，優先建議使用原版 `.nbt`。
- 模組內介面文字目前為簡體中文（含部分中英文預設與粒子識別名稱）。

---

## 📋 版本更新日誌

- **v1.8.0**：**真實煙火物理引擎重構 & 全鏈路深度效能最佳化正式版**——參考 [DynFirework](https://github.com/TianKong-y/DynFirework) 物理動力學重構二階空氣阻力、黑體冷卻、雙/三連裂、菊花/柳樹/棕櫚/交叉分裂/劈啪/頻閃與同步 3D 預覽/圖庫渲染；夜間強制全亮並針對 Iris（`iterationT+3.2.0`）調校無過曝高飽和色彩與清晰星頭；引入 `UiFrameCache` 離屏 UI 影格快取（靜置 >1,400 FPS）、UI 圖元合批、`ParticleVertexBatch` 連續頂點批次寫入、持久星頭與三維弧長距離採樣/視距面積守恆 LOD、連續迫擊砲升空尾焰，以及 `O(N)` 單趟粒子回收/單遍原生步進/零分配粒子擷取，1080p 45 發固定壓測無光影平均幀率提升至 **214.3 FPS**、Iris 光影下提升至 **135.2 FPS**（詳見[最佳化與測試報告](docs/OPTIMIZATION_v1.8.0-beta.5.md)）。

- **v1.7.2**：**互動工作區與動效體驗升級正式版**——支援停靠面板拖曳佈局、智慧吸附預覽與 5 套佈局預設儲存；引入同心圓角、微互動脈衝動畫、4× 超取樣 SDF 摺疊箭頭與多層級可摺疊參數區；新增視口攝影機非線性速度滑桿＋數值輸入框、動態自訂按鍵提示 Tooltip、全介面平滑阻尼滾輪、雙軸捲動新樣式煙火時間軸（同步縮放滑桿），以及橫向拉伸自動增欄與臨界阻尼 S 曲線重排動畫的 3D 圖庫彈窗。
- **v1.7.1**：**視覺優化與 UI/動效重製正式版**——上線 Axiom 風格 3D 視口工作區、脫離玩家自由相機（Voxy 零跳變）、啞光 3D 座標軸與發射/爆炸點拋物線編輯；新增 5 套可自訂主題（`Axiom` 預設 / `VS` / `VS Code` / `Google` / `Win磁貼`）、透明度/圓角/字號滑桿與 2D HSV 取色器；引入 4× 超取樣解析 SDF 同心圓角、零閃爍 Unicode 高清系統字體（36 項抽屜 + 光學垂直置中）、粒子與煙火雙 3D 互動預設圖庫，以及完整 HUD/手持物隱藏與多層級 `P` 鍵直關。
- **v1.6.0**：全面提亮（同色系拉滿亮度、主星幾乎不衰減、閃爍最低保留 55%）；星點速度/色彩與文字點陣加入柏林雜訊擾動；平面圖案改為輕微弧面；AI 編排時間/時長/升空/散布全隨機；匯出目錄支援「瀏覽…」選擇器；修復 `Shot.copy()` 複製 `effects`。

<details>
<summary>📜 查看歷史版本（1.5.0 – 1.0.0）</summary>

- **1.5.0**：預設尺寸 3、發射尾焰縮小與引線火花、AI 同段避讓、三區捲軸與滾輪分區、剪輯快捷鍵與自訂鍵位、5 步驟高亮互動引導、匯出改用資料包函式 + 短 `/function` 指令。
- **1.4.0**：新增 14 個真實彈種 / 42 個常規預設與 22 個節日 × 20 專屬預設（共 634）；新增 6 項物理倍率、10 頁新手教學、AI 編排、原版 `.nbt` 與 `.litematic` 匯出。
- **1.3.0**：彈體放大 1.35 倍，新增煙塵雲/墜落物/風漂移、26 tick 三段加速升空、時長標籤、暫存/恢復、指令方塊 + `/ppanelplay` 伺服器廣播。
- **1.2.0**：向量速度 + 阻尼 + 重力物理重做；新增文字煙火（支援中文）、縮圖、拖曳時間軸、色彩關鍵影格與取色器。
- **1.1.0**：上線煙火秀系統與 `/fireworks` 指令。
- **1.0.0**：首個粒子預設面板版本（14 形狀預設、多層組合、場景 JSON 存讀）。

</details>

---

## 🛠️ 開發者與離線建置

本專案採用**無 Gradle 的離線 `javac` 建置**（Java 25 + 本機 Minecraft 26.1.2 客戶端 jar），完整環境、架構、資料模型、匯出細節與已知坑點請參閱：

- 📘 開發與交接全文：[HANDOFF.md](HANDOFF.md)
- 📌 開發與修改注意事項：[AGENTS.md](AGENTS.md)

```bash
# 在 Git Bash 中建置（產物輸出至 dist/）
./build.sh

# 產生並執行回歸測試（確認 [AUTOTEST] fw validate -> ok=634 bad=0 total=634）
python make_launcher.py TestWorld "-Dparticlepanel.autotest=both"
cmd //c test/run.bat
```

<details>
<summary>📂 原始碼目錄結構（42 個 Java 原始檔）</summary>

```text
src/main/java/com/particlepanel/
├─ ParticlePanelMain.java         # 通用入口：註冊 ShowPayload 與 /ppanelplay
├─ ParticlePanelClient.java       # 客戶端入口：快捷鍵、/ppanel、/fireworks、tick 驅動
├─ net/ShowPayload.java           # 伺服器 -> 客戶端整場演出封包
├─ panel/                         # 資料模型、634 預設、物理運算式、AI 編排、結構/資料包匯出
├─ ui/                            # Particle/Firework/Tutorial 介面、取色器、快捷鍵設定
└─ dev/DevAutoTest.java           # 僅 -Dparticlepanel.autotest=... 時啟用的自測套件
```

</details>

---

<a id="credits"></a>

## 📦 前置模組與致謝

- **核心前置模組**：[**AnotherColorBlock (`particleex`)**](https://github.com/noone89A/AnotherColorBlock)（作者：`noone89`，基於 CC0 協議原模組 *AnotherColorBlock* 的社群維護版，採用 **GNU GPL-3.0** 協議）  
  ParticlePanel 並非獨立粒子渲染引擎——所有粒子的實際產生均直接依托 `AnotherColorBlock` 的 `ParticleUtil` 基礎能力，未複製或重打包前置模組原始碼。請務必前往原倉庫支持或下載相符版本（[Releases](https://github.com/noone89A/AnotherColorBlock/releases)）。
- **物理與視覺參考**：[**TianKong-y/DynFirework**](https://github.com/TianKong-y/DynFirework)（採用 **GNU GPL-3.0** 協議）
  本模組 `1.8.x` 系列的真實煙火動力學參考（二次空氣阻力/終端速度重力垂墜、全亮黑體冷卻尾跡、Crossette/Crackle/Strobe 等煙火物理行為設計）靈感源自開源專案 `DynFirework`，並在本專案中以乾淨的 Java 原生實作重新建構；感謝原作者的探索與開源貢獻。
- **依賴框架**：[Fabric Loader](https://github.com/FabricMC/fabric-loader) & [Fabric API](https://github.com/FabricMC/fabric)
- **開源協議**：本專案以 **[GNU GPL-3.0](LICENSE)** 協議開源，與前置模組 `AnotherColorBlock` 及參考專案 `DynFirework` 的 GPL-3.0 協議完全相容；本專案與 `noone89`、`DynFirework` 作者、原 CC0 作品作者及 Mojang Studios 均無任何隸屬、贊助或認可關係。

### 🤝 貢獻者 / Contributors

- **[jiaotianjian67](https://github.com/jiaotianjian67)** — 專案發起人與維護者 / Project Creator & Maintainer
- **GPT (OpenAI)** — AI 協作貢獻者（早期架構、煙火系統與核心邏輯協作開發）
- **Antigravity (Google DeepMind)** — AI 協作貢獻者（1.7.x 視覺與 UI/動效重製、工程測試與發布協作）

---

<a id="star-history"></a>

## 📈 專案成長 · Star History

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
