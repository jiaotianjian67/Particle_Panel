<div align="center">

<img src="src/main/resources/assets/particlepanel/icon.png" width="76" alt="ParticlePanel" />

# ParticlePanel

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · **日本語**

**Minecraft の中でパーティクルを重ね、打ち上げからフィナーレまで花火を演出。**

花火プリセット 634 種 · 行事別セット 22 種 · マルチトラック編集 · コマンドブロック再生

[![Minecraft 26.1.2](https://img.shields.io/badge/Minecraft-26.1.2-34765e)](#download) [![Fabric](https://img.shields.io/badge/Fabric-0.17.0%2B-665785)](#download) [![Downloads](https://img.shields.io/github/downloads/jiaotianjian67/Particle_Panel/total?color=256b9c)](https://github.com/jiaotianjian67/Particle_Panel/releases) [![GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-485466)](LICENSE)

**[正式版をダウンロード 1.8.0](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0)**　·　[先行版を試す 1.8.1-beta.1](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.1-beta.1)　·　[更新履歴](https://github.com/jiaotianjian67/Particle_Panel/releases)

<a id="showcase"></a>

![全 45 発の夜空に重なる金色の尾と赤い牡丹](screenshots/night/skyline.png)

<sub>全 45 発の夜空に重なる金色の尾と赤い牡丹 · ParticlePanel 1.8.0 · Iris / iterationT 3.2.0 High · 1920 × 1080</sub>

[導入方法](#download) · [初めての花火ショー](#quickstart) · [パーティクルの配置](#particles) · [画面と画質](#quality) · [外観プレビュー](#appearance) · [書き出しとマルチプレイ](#export) · [開発と謝辞](#credits)

</div>

<a id="download"></a>

## 導入方法

**Minecraft 26.1.2**、Java 25、Fabric Loader 0.17.0 以上を使用します。同じゲーム環境の `mods/` フォルダーに次の 3 つを入れ、ゲームを再起動してください。

1. [Fabric API](https://github.com/FabricMC/fabric/releases) · `0.153.0+26.1.2`
2. [AnotherColorBlock (ParticleEx)](https://github.com/noone89A/AnotherColorBlock/releases) · `AnotherColorBlock-26.1.2.jar`
3. **ParticlePanel** · 次のうち一方だけを導入します。

| バージョン | 用途 |
| --- | --- |
| [1.8.0](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0) | 初めての方におすすめの正式版。打ち上げの軌跡、3D ギャラリー、複数トラックのタイムライン、コマンドブロックへの書き出しに対応。 |
| [1.8.1-beta.1](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.1-beta.1) | 大玉の密度を高め、尾を細くしたい方や、開花時の煙を消したい方向けの先行版。 |

> 正式版のファイルは `particlepanel-1.8.0+26.1.2.jar` です。配布ページの `SHA256SUMS.txt` で照合できます。画像はすべて夜のゲーム内で撮影しました。シェーダーは任意で、明るさや光のにじみは設定により変わります。

<a id="quickstart"></a>

## 初めての花火ショー

`/fireworks` を入力するか、**P** を押して上部の「烟花秀」タブを選びます。編集中もゲームは進むので、夜空がよく見える場所に移動しましょう。

![左のプリセット、中央の花火、右の設定、下のタイムラインを並べた夜間のエディター](screenshots/night/timeline.png)

1. **一発目を選ぶ。** 左のギャラリーで赤い牡丹を試し、タイムラインに追加。右側で開花位置を調整し「预览这一发」で確認します。
2. **間を調整する。** 金色の柳を牡丹の後に追加します。クリップをドラッグして位置を、右端で長さを変え、**Space** で再生・停止します。
3. **構図を決める。** ハンドルで両端を移動し、**Alt** で片側だけを動かします。**Ctrl** で半ブロック刻みに合わせ、**Tab** で画面表示を切り替えます。
4. **保存する。** **Ctrl+S** で `config/particlepanel/shows/` に保存されます。JSON を渡せば、ほかの人も編集を続けられます。

**編集キー**　`Ctrl+C` / `Ctrl+V` コピーと貼り付け · `Ctrl+D` 複製 · `Delete` 削除 · `Ctrl+Z` / `Ctrl+Y` 元に戻す・やり直す

<a id="features"></a>

### 演目を増やす

| ギャラリーで花火を回転 | 夜空に開くハート形の花火 |
| :---: | :---: |
| ![ギャラリーで花火を回転](screenshots/night/shells.png) | ![夜空に開くハート形の花火](screenshots/night/heart.png) |

- **形を選ぶ。** 通常の 194 種類と、行事ごとに 20 種類ずつの 22 セット、計 634 種類から選べます。プレビューをドラッグして回転し、ダブルクリックで元に戻します。
- **一発ずつ調整する。** 初速、空気抵抗、重力、明滅を調整し、最大 5 個のキーフレームで色を変えられます。文字花火には最大 24 文字を入力できます。
- **下書きを作る。** 「AI编排」はテーマ、長さ、密度、フィナーレの一斉打ち上げをもとに、ローカルで演目を自動生成します。まずは 30 秒で作り、見せ場に好きな花火を移してみましょう。

<details>
<summary>場面に合わせた花火の選び方</summary>

| 演出 | 組み方 |
| --- | --- |
| 丸い花で開幕 | 牡丹が広がったところで、尾を長く引く菊を重ねます。 |
| 金色の雨 | 柳を高い位置で開かせ、星が落ちるまで数秒待ちます。 |
| 形を見せる | ハートや文字の前後に間を取り、観客の位置から向きを確かめます。 |
| 立体的なフィナーレ | 左右の噴水を交互に出し、中央上空で多段の花火を開かせます。 |

</details>

<a id="particles"></a>

## パーティクルの配置

**P** または `/ppanel` で開きます。Y 軸の周りを回転するリングに、上昇するらせんを重ねてみましょう。半径、色、数、寿命をレイヤー別に調整できます。正面、照準位置、指定座標、足元から原点を選び、「生成」で一度だけ、「循环」で繰り返し表示します。

| 3D ギャラリーで形状を選択 | 夜景の中でレイヤーを配置 |
| :---: | :---: |
| ![3D ギャラリーで形状を選択](screenshots/night/shapes.png) | ![夜景の中でレイヤーを配置](screenshots/night/scene.png) |

14 種類の形状、22 種類の粒子、12 種類の動きを組み合わせられます。保存先は `config/particlepanel/scenes/` です。プレビューは自分の画面だけに表示されます。

<a id="quality"></a>

## 画面と画質

**1.8.0** · 上部の「外观」で 5 つのテーマ、透明度、文字サイズ、配色を選べます。「布局」でパネル配置を、タイムラインの「键位」でキー割り当てを変更できます。

<a id="appearance"></a>

### 外観プレビュー · 1.8.0

画像をクリックすると 1080p の原寸で表示できます。

**Axiom · 初期設定**

[![Axiom · 初期設定](screenshots/night/preset-axiom.png)](screenshots/night/preset-axiom.png)

同じ夜景、視点、タイムラインで、ほかの 4 種類のテーマのタイトルバー、ボタン、選択表示を比較できます。

| **VS** | **VS Code** |
| :---: | :---: |
| [![VS](screenshots/night/preset-vs.png)](screenshots/night/preset-vs.png) | [![VS Code](screenshots/night/preset-vscode.png)](screenshots/night/preset-vscode.png) |

| **Google** | **Windows タイル** |
| :---: | :---: |
| [![Google](screenshots/night/preset-google.png)](screenshots/night/preset-google.png) | [![Windows タイル](screenshots/night/preset-windows-tile.png)](screenshots/night/preset-windows-tile.png) |

<details>
<summary>配色・フォント・レイアウトの調整</summary>

| Axiom · テーマ色と透明度 | Google · カラーピッカーと配色 |
| :---: | :---: |
| [![Axiom · テーマ色と透明度](screenshots/night/axiom.png)](screenshots/night/axiom.png) | [![Google · カラーピッカーと配色](screenshots/night/theme.png)](screenshots/night/theme.png) |

| フォントと文字サイズ | 角の丸み · 6 px |
| :---: | :---: |
| [![フォントと文字サイズ](screenshots/night/fonts.png)](screenshots/night/fonts.png) | [![角の丸み · 6 px](screenshots/night/corners.png)](screenshots/night/corners.png) |

| レイアウトの管理 | フローティング設定パネル |
| :---: | :---: |
| [![レイアウトの管理](screenshots/night/layouts.png)](screenshots/night/layouts.png) | [![フローティング設定パネル](screenshots/night/floating.png)](screenshots/night/floating.png) |

</details>

### パフォーマンス設定 · 1.8.1-beta.1

両エディターの共通設定「设置」から外観、キー、性能を選べます。「性能」のスライダーを離すと端末に保存され、次の開花から反映されます。

![描画の細かさと開花時の煙](screenshots/night/performance.png)

- 5 段階の設定で星 1 個が 1 ティックに出す通常の尾の粒子数を 1～5 個に制限します。初期値は 4（细腻）。大玉は広がりに応じて星を補います。
- 開花時の煙は既存の演目でも初期設定でオフです。オンにすると各花火の煙の倍率が適用されます。打ち上げ中の煙は残ります。
- シェーダー使用時に重ければ 3（均衡）をお試しください。全体の追跡上限は 45,000 個です。フレームレートは視点、解像度、シェーダー、同時に開く花火の数で変わります。

<a id="export"></a>

## 書き出しとマルチプレイ

タイムラインを石のボタン付きコマンドブロックの構造物として書き出せます。初めてならバニラの `.nbt` 形式がおすすめです。

1. 「导出」でバニラの構造物を選択します。シングルプレイではデータパックと構造物がワールドに保存されたことを確認してから `/reload` を実行します。
2. 書き出した `command.txt` の `/function particlepanel:<名前>` をそのまま実行して試します。生成された名前の末尾の識別子も含めてください。
3. 同じ名前で `/place template minecraft:<名前>` を実行し、設置したボタンを押すと再生できます。

**マルチプレイ** · サーバーと観客全員に上記の 3 つの MOD が必要です。管理者はコマンドブロックを有効にし、サーバーのワールド内の `datapacks/` に ZIP、`generated/minecraft/structure/` に NBT を置いてから、上の手順で読み込んでください。

<details>
<summary>保存先と書き出しファイル</summary>

| ゲームフォルダーからの相対パス | 用途 |
| --- | --- |
| `config/particlepanel/shows/` | 花火ショーの JSON |
| `config/particlepanel/scenes/` | シーンの JSON |
| `config/particlepanel/stash.json` | 一時保存した演目 |
| `config/particlepanel/shortcuts.json` | 編集キー |
| `config/particlepanel/firework-quality.txt` | 描画の細かさと開花時の煙 · 1.8.1-beta.1 |
| `config/particlepanel/exports/` | 演目、コマンド、説明書、構造物、データパックの標準出力先 |

`.litematic` は `schematics/` にも出力できます。Litematica での読み込みは未検証です。

</details>

<a id="credits"></a>

## 開発と謝辞

JDK 25 と Git Bash を使用します。[環境構築の手順](HANDOFF.md) に従って依存関係とパスを設定し、`./build.sh` を実行すると `dist/` に JAR が生成されます。

[リリース](https://github.com/jiaotianjian67/Particle_Panel/releases) · [1.8.0 計測結果](docs/optimization/benchmarks.md#b5) · [画質比較](docs/optimization/benchmarks.md#b6) · [バージョンの系譜](docs/VERSIONS.md) · [不具合報告](https://github.com/jiaotianjian67/Particle_Panel/issues)

- [AnotherColorBlock / ParticleEx](https://github.com/noone89A/AnotherColorBlock) · パーティクルの生成に必要な前提 MOD。
- [TianKong-y/DynFirework](https://github.com/TianKong-y/DynFirework) · 1.8.x の空気抵抗、尾の冷却、十字分裂、明滅の表現で参考にしたプロジェクトです。別途導入する必要はありません。
- [Fabric Loader](https://github.com/FabricMC/fabric-loader) · [Fabric API](https://github.com/FabricMC/fabric)
- メンテナー [jiaotianjian67](https://github.com/jiaotianjian67) · 開発協力 GPT (OpenAI), Antigravity (Google DeepMind)

[GNU GPL-3.0](LICENSE) · 本プロジェクトは独立して開発されており、Mojang Studios および上記 MOD の作者とは提携していません。

<a id="star-history"></a>
<details>
<summary>Star History</summary>

[![Star History](https://api.star-history.com/svg?repos=jiaotianjian67/Particle_Panel&type=Date)](https://www.star-history.com/#jiaotianjian67/Particle_Panel&Date)

</details>
