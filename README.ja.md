<div align="center">

<img src="src/main/resources/assets/particlepanel/icon.png" width="96" alt="ParticlePanel Icon" />

# 🎆 ParticlePanel · パーティクルパネル & 花火ショー

**Minecraft 26.1.2（Fabric）向け インゲーム パーティクルプリセットパネル & 634種リアル花火ショーエディター**  
*前提MOD [AnotherColorBlock (ParticleEx)](https://github.com/noone89A/AnotherColorBlock) 用のクライアント／サーバー拡張MOD*

<p>
  <a href="README.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文</a> · <a href="README.en.md">English</a> · <strong>日本語</strong>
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

[📥 ダウンロードと導入](#download) · [🖼️ スクリーンショット](#showcase) · [✨ 主な機能](#features) · [🚀 クイックスタート](#quickstart) · [🧱 コマンドブロック出力](#export) · [📦 前提MOD・ライセンス](#credits) · [📈 プロジェクト成長](#star-history)

<br />

<img src="screenshots/fireworks_show.png" width="820" alt="ParticlePanel 花火打ち上げ＆爆発プレビュー" />

</div>

---

<a id="download"></a>

## 📥 ダウンロードと導入

> [!IMPORTANT]
> 本MODは **[AnotherColorBlock（ParticleEx）](https://github.com/noone89A/AnotherColorBlock)** の拡張MODです。**AnotherColorBlock と Fabric API の両方が必須**であり、不足している場合は不完全な読み込みを防ぐため Fabric が起動を拒否します。

### 📦 最新リリース

- **GitHub Releases**：👉 **[ParticlePanel Releases（最新正式版 v1.8.0+26.1.2）](https://github.com/jiaotianjian67/particlepanel/releases/latest)**
- 配布ファイル：
  - `particlepanel-<version>+26.1.2.jar` — MOD本体（クライアント・サーバー両用）
  - `SHA256SUMS.txt` — ハッシュ検証ファイル

### 🧩 動作環境と依存関係

| 項目 | バージョン要件 | 備考 / 入手先 |
| --- | --- | --- |
| **Minecraft** | `26.1.2`（`>=26.1 <26.2`） | Java 25（公式ランチャー同梱の `java-runtime-epsilon` で動作） |
| **Fabric Loader** | `>=0.17.0` | `0.19.3` で回帰テスト済み |
| **Fabric API** | `0.153.0+26.1.2` | [FabricMC/fabric](https://github.com/FabricMC/fabric) |
| **AnotherColorBlock (`particleex`)** | `26.1.2`（`>=1.0.0`） | **必須前提MOD**：[noone89A/AnotherColorBlock](https://github.com/noone89A/AnotherColorBlock)（[Releases](https://github.com/noone89A/AnotherColorBlock/releases)） |

### 🔧 インストール手順

1. 以下の3つの `.jar` を `mods/` フォルダに配置します：
   - `AnotherColorBlock-26.1.2.jar`
   - `fabric-api-0.153.0+26.1.2.jar`
   - `particlepanel-1.8.0+26.1.2.jar`（[Releases](https://github.com/jiaotianjian67/particlepanel/releases/latest) から取得）
2. **シングルプレイ**：Minecraft `26.1.2` Fabric クライアントをそのまま起動します。
3. **マルチプレイでのショー再現**（`environment: "*"`）：
   - 自分だけのプレビュー用途であればクライアント側のみの導入で動作します。
   - 「コマンドブロック出力＋ボタンでサーバー全体へ花火ショーを再現」する場合は、**サーバーと閲覧する全クライアント双方**に ParticlePanel と AnotherColorBlock を導入してください（バニラクライアントではパーティクルが表示されません）。

---

<a id="showcase"></a>

## 🖼️ スクリーンショット

| 🎆 花火ショーエディター（サムネイル＋タイムライン） | 🎇 打ち上げ軌跡＆爆発ショー |
| :---: | :---: |
| ![花火ショーエディター](screenshots/fireworks_ui.png) | ![花火ショー](screenshots/fireworks_show.png) |

| ✍️ カスタム／日本語・中国語テキスト花火 | 🎨 カラーキーフレーム＆ピッカー |
| :---: | :---: |
| ![テキスト花火](screenshots/fireworks_text.png) | ![カラーピッカー](screenshots/fireworks_picker.png) |

| 🤖 AI ショー自動編成 | 🏮 22種類の季節・祝祭プリセット |
| :---: | :---: |
| ![AI自動編成](screenshots/fireworks_ai.png) | ![祝祭テンプレート](screenshots/fireworks_festival.png) |

| 🧱 コマンドブロック／データパック出力 | ⏱️ タイムライン（再生時間ラベル＆ドラッグ編集） |
| :---: | :---: |
| ![コマンドブロック出力](screenshots/fireworks_export.png) | ![タイムライン](screenshots/fireworks_timeline.png) |

<details>
<summary>📸 その他のスクリーンショット（パーティクルパネル / 44種花火一覧 / ガイド / シーン）</summary>

| 🎛️ パーティクルプリセットパネル | ✨ パーティクルシーン表示 |
| :---: | :---: |
| ![パーティクルパネル](screenshots/panel.png) | ![シーン表示](screenshots/showcase.png) |

| 🎇 44種類のクラシック花火一覧 | 🧭 5ステップハイライトガイド |
| :---: | :---: |
| ![花火一覧](screenshots/fireworks_gallery.png) | ![インタラクティブガイド](screenshots/fireworks_guide.png) |

</details>

---

<a id="features"></a>

## ✨ 主な機能

### 0. 🖥️ Axiom 風 3D ビューポート作業空間＆テーマ刷新（`v1.7.1`）
- **4辺ドッキング型ライブビューポート**：左ライブラリ・右インスペクタ・下タイムライン・中央 100% 透過 3D ゲーム画面。上部並列タブでパーティクルパネルと花火ショーを切り替えつつ単一カメラを共有し、`Tab` で手持ちアイテム・他MOD含む全 HUD を非表示化（終了時復元）、`P` キーで開いたサブ画面ごと一括クローズできます。
- **自由カメラ＆マット 3D ギズモ**：プレイヤー眼位からジャンプ無しで起動（Voxy 等の遠景 LOD 再読込を防止）。Orbit / Pan / Fly / Focus / Modal Grab 操作と、花火の発射点・爆発点の放物線編集（通常全体移動、`Alt` で単点移動、`Ctrl` で `0.5` ブロック吸着）に対応。
- **5種のテーマ＆SDF アンチエイリアス角丸**：`Axiom`（既定）・`VS`・`VS Code`・`Google`・`Winタイル` を搭載し、透明度・角丸・文字サイズ（`100%` 基準）スライダーや 2D HSV カラーピッカーに対応。4× 超解像 SDF 同心角丸とゼロフリッカー Unicode システムフォント（36書体ドロワー＋インク基準の垂直中央補正）を採用。
- **リアルタイム 3D インタラクティブ図鑑**：パーティクルと花火の双方に左ドラッグ 3D 回転・ダブルクリックリセット・ミニ 3D 軸表示・試射プレビュー・ワンクリック追加が可能な高精細 3D ギャラリーを内蔵。

### 1. 🎆 花火ショーエディター（634種類のプリセット）
- **豊富なプリセット**：**59種の花火ファミリー** × 2〜5配色（**通常194種**）＋ **22種の祝祭** × 20専用プリセット（**440種**）＝ **計634種**。
- **v1.6.0 ビジュアル強化**：
  - 高彩度 `vivid` パレット、主星の減衰をほぼゼロ（`0.9995`）にし、点滅の最低輝度を 55% に維持；
  - パーリンノイズによる星点の速度・色・文字ドットマトリクスへの揺らぎ付与で機械的な格子感を軽減；
  - 平面パターンを3層重ねから緩やかな曲面（`w = u * 0.16`）へ刷新し、放射拡散にも個別速度揺らぎを追加。
- **リアル物理演算**：ベクトル初速＋空気抵抗＋重力加速度＋中心フラッシュ＋煙雲＋風で流れる燃えかす；平面パターンはプレイヤー視点に合わせて自動回転；ショットごとに6種の物理倍率（重力・点滅・尾跡・破片・煙・金粉）を調整可能。
- **テキスト花火**：AWT フォントラスタライズにより最大24文字（日本語・中国語・英数字）を花火化（システムに CJK フォントが無い場合はリングへフォールバック）。
- **カラーキーフレーム＆ピッカー**：1ショット最大5個のキーフレームで寿命に沿った滑らかな色補間に対応（RGB バー・HEX 入力・16色パレット内蔵）。
- **マルチトラック・タイムライン**：トラック自動段積み、「継続時間 Xs」表示、ドラッグでタイミング調整、右端ドラッグで継続時間変更（0.5〜40秒）、ホイール移動、`-`/`+` ズーム、再生終了時の自動一時保存（Stash）＆復元対応。

### 2. 🎛️ パーティクルプリセットパネル（14形状 × 22パーティクル × 12モーション）
- 複数の幾何学レイヤーを重ね合わせ、パーティクル種類・単色/グラデ/虹色・不透明度・半径・数・揺らぎ・厚み・モーション速度/強度・寿命・遅延・オフセットをリアルタイム編集。
- `目の前` / `照準` / `カスタム座標` / `足元` の基準点とループ再生に対応し、`config/particlepanel/scenes/<名前>.json` に保存可能。

### 3. 🤖 AI 自動編成＆インタラクティブガイド
- **AI ショー編成**：総時間（10秒〜10分）、6テーマ、22祝祭プール、密度、規模、パターン比率、フィナーレ斉射を設定可能。同時間帯の3D距離（±160 tick 内で30ブロック以上）を自動回避し、タイミング・継続時間・打ち上げ有無・ばらつきをランダム生成。
- **ガイドと操作性**：初回起動時に画面内 **5ステップのハイライトガイド** を自動開始（10ページの完全マニュアルも搭載）。3ペインそれぞれのドラッグ可能なスクロールバーとカスタマイズ可能なショートカットキーに対応。

<details>
<summary>📚 リファレンス詳細（14形状 / 12モーション / 59花火ファミリー / 物理計算式）</summary>

#### パーティクルパネル：14形状＆12モーション
- **形状プリセット**：球体（フィボナッチ）、リング、二重らせん、ハート、五芒星、銀河（4本腕）、花火バースト、雪の結晶、DNA 二重らせん、立方体（12辺）、正弦波グリッド、竜巻、渦巻き、惑星軌道（3傾斜リング）。
- **モーション**：`静止`、`Y軸回転`、`Z軸回転`、`拡散`、`収縮`、`上昇`、`落下`、`らせん上昇`、`波打ち`、`虹色循環`、`点滅`、`傾斜軌道`。

#### 花火ファミリー分類（59ファミリー / 634プリセット）
| カテゴリ | 含まれるファミリー |
| --- | --- |
| **球形** | 牡丹、菊、柳、銀冠、星雲、蜂群、タンポポ、ストロボ、クラックル、変色、クラゲ、クロスエット、ホーステール、グリッター、スウォーム |
| **リング** | 芯入りリング、リング、二重リング、三重リング、土星、傾斜リング |
| **パターン** | ハート、五芒星、六芒星、十字、X字、雪の結晶、スマイル、蝶、バラ、蓮、立方体、銀河、らせん、ダイヤ、三角、音符、ゴースト |
| **エフェクト** | ヤシ、滝、孔雀、扇、風車、波、竜巻、魚群、パラシュート、銀蛇 |
| **コンボ** | 二重芯、二段咲き、三段咲き、マルチブレイク |
| **地上** | 火山、噴水、マイン（地上礼花） |
| **ロケット** | 彗星、流星、ロケット |
| **テキスト** | LOVE、2026、你好、新年快楽、カスタム（最大24文字） |
| **祝祭（×22）** | 各祝祭20種（計440種）、ライブラリ上部の `< 祝祭名 >` で切替 |

#### 物理表現式（変数：`x y z t cr cg cb alpha vx vy vz dx dy dz ddis cx cy cz`）
| 項目 | 計算式 / 仕様 | デフォルト参考値 |
| --- | --- | --- |
| 主星速度 | `vx = K·dx·D^t` | `K=3.0`, `D=0.72` |
| 重力加速度 | `vy -= G·t` | 通常 `0.0008`、柳 `0.0032`、ヤシ `0.0030` |
| 輝度減衰 | `cr/cg/cb *= C` | 主星はほぼ減衰なし（`0.9995`） |
| 透明度 | `alpha = max(0, 1 - t/L)` | `L` = 寿命 |
| 点滅 | `(b + (1-b)·|sin(t·f)|)` | 最低55%の輝度を維持 |
| 煙 / 燃えかす | 緩やかな上昇煙＋強重力＆風漂流の破片 | `EffectParams` でショット別倍率調整 |

</details>

---

<a id="quickstart"></a>

## 🚀 クイックスタート

| 機能 | キー / コマンド |
| --- | --- |
| パーティクルパネル | **P** キー（変更可）または `/ppanel` |
| 花火ショーエディター | パネル下部の「**烟花秀**」ボタンまたは `/fireworks` |

### おすすめの制作手順
1. 左側の花火ライブラリから好きなプリセットを選択（サムネイルで展開後の形状を確認できます）。
2. タイムライン上でブロックを左右にドラッグして時刻を調整、右端ドラッグで継続時間を調整、右側パネルでオフセットや散布範囲を設定。
3. 「**预览这一发**」で単発確認、「**播放**」で全体（ループ可）を再生。
4. `config/particlepanel/shows/<名前>.json` に保存、または「**AI编排**」で下書きを作ってから微調整します。

> **デフォルトショートカット**（「键位」ダイアログで再割当可能）：  
> `Delete` 削除 · `Ctrl+C` / `Ctrl+V` コピー＆ペースト · `Ctrl+D` 複製 · `Ctrl+S` 保存 · `Ctrl+Z` / `Ctrl+Y` 元に戻す/やり直し · `Space` 再生/停止

---

<a id="export"></a>

## 🧱 コマンドブロック出力とマルチプレイ再現

花火ショー下部の「**导出（Export）**」から、ショー全体をワンボタン再生可能な構造物として書き出せます：

1. **バニラ構造物 `.nbt`** または **Litematica `.litematic`** を選択（参照ボタンで出力先フォルダを指定可能）。
2. データパック関数 `particlepanel:<構造名>` を生成し、短縮コマンド `/function particlepanel:<構造名>` をクリップボードにコピー：
   - シングルプレイでは `saves/<ワールド>/datapacks/` へ自動出力（ゲーム内で **`/reload`** 実行で有効化）；
   - バニラ構造物は `generated/minecraft/structure/`、Litematica は `schematics/` へ出力されます。
3. `/place template minecraft:<構造名>`（またはストラクチャーブロック）で **土台＋コマンドブロック＋石のボタン** を設置。
4. ボタンを押すと `/ppanelplay <base64>` が実行され、ParticlePanel + AnotherColorBlock を導入済みの全クライアントへショーが配信・再現されます。

### ⚠️ パフォーマンスと注意点
- パーティクルパネルは1シーン `6,000` 粒子以内を推奨（`Runner` 上限：`MAX_TRACKED = 45000`、`MAX_SPAWN_PER_TICK = 3600`）。
- 編集画面を開いている間もワールドは停止しません。安全な開けた場所で空に向けて再生してください。
- Minecraft `26.1.x` 専用です。`.litematic` 出力は実機 Litematica 環境でのロード未検証のため、バニラ `.nbt` の利用を推奨します。
- MOD 内の UI 表記は現在簡体字中国語がベースです（一部英語／中国語識別子を含む）。

---

## 📋 更新履歴（Changelog）

- **v1.8.0**：**リアル花火物理エンジン刷新 & 全領域ディープ最適化正式版**——[DynFirework](https://github.com/TianKong-y/DynFirework) 着想の二次空気抵抗・黒体冷却・多段破裂/クロセット/クラックル/ストロボ物理および同期 3D ギャラリープレビューを再構築し、夜間フルブライトと Iris シェーダー下でも白飛びしない高彩度発色へ調整。オフスクリーン UI キャッシュ（静止時 >1,400 FPS）、UI バッチ描画、`ParticleVertexBatch` 一括頂点書き込み、永続星頭＆三次元弧長距離 LOD 軌跡、連続打ち上げトレイル、`O(N)` 粒子回収・単一パス弾道ステップ・ゼロアロケーション抽出を導入し、1080p 45発負荷テストでシェーダーなし **214.3 FPS** / Iris 有効時 **135.2 FPS** を達成（詳細は[最適化レポート](docs/OPTIMIZATION_v1.8.0-beta.5.md)を参照）。

- **v1.7.2**：**ドック配置・タイムライン・モーション体験刷新正式版**——ドラッグ移動・8方向リサイズ可能なドックレイアウト＆重複なしスナッププレビュー、最大5件のレイアウトプリセット保存に対応；同心角丸・マイクロインタラクション・SDF アンチエイリアス展開矢印・多段階折りたたみパラメータ欄、対数カメラスピードスライダー＋数値入力、テーマ統一ツールチップ＆動的キーバインド表示、滑らかな減衰ホイールスクロール、縦横デュアルスクロール＆ズーム同期対応の花火タイムライン、および横方向ストレッチ・自動列数リフロー＋臨界減衰 S 字アニメーションを備えた 3D ギャラリーを実装。
- **v1.7.1**：**ビジュアル最適化＆UI・モーション刷新正式版**——Axiom 風 3D ビューポート作業空間、Voxy 対応ゼロジャンプ自由カメラ、マット 3D ギズモ＆発射/爆発点放物線編集、5種カスタムテーマ（`Axiom` 既定 / `VS` / `VS Code` / `Google` / `Winタイル`）＆ 2D HSV ピッカー、4× SDF 同心角丸、ゼロフリッカー高精細システムフォント（36書体ドロワー＋光学中央補正）、パーティクル／花火 3D 対話ギャラリー、手持ち/HUD 完全非表示、多階層 `P` クローズを実装。
- **v1.6.0**：全体的な高輝度化（彩度強調・主星減衰ほぼゼロ・点滅下限55%）；星点速度/色および文字ドットへのパーリンノイズ付与；平面パターンの緩やかな曲面化；AI 編成のランダム化強化；出力先フォルダ参照ダイアログ追加；`Shot.copy()` の `effects` コピー修正。

<details>
<summary>📜 過去のバージョン（1.5.0 – 1.0.0）</summary>

- **1.5.0**：初期サイズ3、打ち上げ軌跡縮小＆導火線スパーク、AI 位置衝突回避、3ペインスクロールバー＆マウスホイール領域判定、ショートカット編集、5ステップガイド、データパック `/function` 出力対応。
- **1.4.0**：14種リアル花火（42プリセット）＋22祝祭×20種（計634）、ショット別6種物理倍率、10ページマニュアル、AI 編成、`.nbt` / `.litematic` 出力。
- **1.3.0**：1.35倍大型化、煙雲・落下燃えかす・風漂流、3段加速打ち上げ、Stash/復元、サーバー配信 `/ppanelplay`。
- **1.2.0**：物理演算刷新（速度ベクトル・減衰・重力・点滅・余燼）、テキスト花火、サムネイル、ドラッグタイムライン、カラーキーフレーム＆ピッカー。
- **1.1.0**：花火ショーエディター＆ `/fireworks` 実装。
- **1.0.0**：パーティクルプリセットパネル初版（14形状・多層構成・JSON保存）。

</details>

---

## 🛠️ 開発者向け・オフラインビルド

本プロジェクトは Gradle を使わず、Java 25＋ローカルの Minecraft `26.1.2` jar を用いた**オフライン `javac` ビルド**を採用しています：

- 📘 開発・引き継ぎドキュメント：[HANDOFF.md](HANDOFF.md)
- 📌 注意事項チェックリスト：[AGENTS.md](AGENTS.md)

```bash
# Git Bash でビルド（dist/ へ出力）
./build.sh

# 回帰テスト実行（[AUTOTEST] fw validate -> ok=634 bad=0 total=634 を確認）
python make_launcher.py TestWorld "-Dparticlepanel.autotest=both"
cmd //c test/run.bat
```

<details>
<summary>📂 ソース構成（Java 42ファイル）</summary>

```text
src/main/java/com/particlepanel/
├─ ParticlePanelMain.java         # 共通エントリーポイント（ShowPayload & /ppanelplay）
├─ ParticlePanelClient.java       # クライアントエントリー（キー・コマンド・tick）
├─ net/ShowPayload.java           # サーバー→クライアント演出パケット
├─ panel/                         # データモデル、634プリセット、物理式、AI、構造/データパック出力
├─ ui/                            # パネル/花火/チュートリアル画面、カラーピッカー、キー設定
└─ dev/DevAutoTest.java           # -Dparticlepanel.autotest=... 指定時のみ有効な自動テスト
```

</details>

---

<a id="credits"></a>

## 📦 前提MODとクレジット

- **必須前提MOD**：[**AnotherColorBlock (`particleex`)**](https://github.com/noone89A/AnotherColorBlock)（作者：`noone89`、CC0 版 *AnotherColorBlock* から派生したコミュニティメンテナンス版、**GNU GPL-3.0**）  
  ParticlePanel は独立したパーティクルエンジンではなく、パーティクル生成に `AnotherColorBlock` の `ParticleUtil` を直接利用しています（前提MODのソースは再配布していません）。対応版は [noone89A/AnotherColorBlock Releases](https://github.com/noone89A/AnotherColorBlock/releases) より入手してください。
- **物理演出リファレンス**：[**TianKong-y/DynFirework**](https://github.com/TianKong-y/DynFirework)（**GNU GPL-3.0**）
  `1.8.x` シリーズのリアルな花火物理挙動（二次空気抵抗・終端速度による落下曲線・黒体冷却発光トレイル・Crossette/Crackle/Strobe 挙動など）の設計はオープンソースプロジェクト `DynFirework` から着想を得て、クリーンな Java ネイティブ実装として構築されています。原作者の公開に心より感謝いたします。
- **フレームワーク**：[Fabric Loader](https://github.com/FabricMC/fabric-loader) & [Fabric API](https://github.com/FabricMC/fabric)
- **ライセンス**：本MODは **[GNU GPL-3.0](LICENSE)** の下で公開されており、`AnotherColorBlock` および `DynFirework` の GPL-3.0 ライセンスと完全に互換性があります。`noone89`、`DynFirework` 作者、原 CC0 版作者、および Mojang Studios とは一切関係ありません。

### 🤝 コントリビューター / Contributors

- **[jiaotianjian67](https://github.com/jiaotianjian67)** — プロジェクト発案・メンテナー
- **GPT (OpenAI)** — AI コントリビューター（初期アーキテクチャ・花火システム・コア実装協力）
- **Antigravity (Google DeepMind)** — AI コントリビューター（1.7.x ビジュアル／UI・モーション刷新、検証およびリリース協力）

---

<a id="star-history"></a>

## 📈 プロジェクト成長 · Star History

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
