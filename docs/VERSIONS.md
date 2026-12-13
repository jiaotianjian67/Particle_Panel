# ParticlePanel 版本关系

实线表示代码继承或合并，虚线表示发布版本取代关系。蓝色为正式版，橙色为预发布版。1.8.0 的五个 Beta 通过独立 PR 留存。

```mermaid
flowchart TD
  v16["1.6.0 · d3efd42"] --> b17["1.7.0-b1 · 3e8e384"] --> b171["1.7.1-b1 · 63ea26c"]
  b171 --> v171["1.7.1 · b5803dd · #10"]
  v171 --> b172["1.7.2-b1 · #20 · 布局"] --> b172b["b2 · #22 · 交互"]
  b172b --> b172c["b3 · #24 · 图库"] -->|发布准备 #25| v172["1.7.2 · 0a82693 · #8"]
  v172 -. 取代 .-> v171
  v172 --> b1["1.8.0-b1 · #31 · 烟花物理"]
  b1 --> b2["b2 · #28 · 面板缓存和尾迹"]
  b2 --> b3["b3 · #32 · 节奏和光影"]
  b3 --> b4["b4 · #34 · 顶点批量写入"]
  b4 --> b5["b5 · #36 · 持久星头和距离采样"]
  b5 --> prep["发布准备 · 8b816ba"]
  prep -->|#37| beta["beta/1.8 · 7dcb651"]
  beta -->|第二父提交 · #38| v18["main · v1.8.0 · 4f6de80"]
  v172 -->|第一父提交| v18
  v18 -. 取代旧稳定版 .-> v172
  v18 -. 收录并取代测试版 .-> b5
  v18 -->|开发基线| next["1.8.1-beta.1 · PR #40 · 设置与烟花细节"]
  next --> base19["beta/1.8 · #47 · ce59ea6"]
  base19 --> maintenance["1.8.1-beta.2 · 碰撞验证 · 计划"]
  base19 --> line19["beta/1.9 · 本地开发基线"]
  line19 --> dev19["1.9.0-beta.1 · PR #49 · 81cca2f · 多人托管"]
  dev19 --> sync19["1.9.0-beta.2 · Issue #50 · 演出校时、恢复与暂停"]
  sync19 -. 取代 .-> dev19
  classDef stable fill:#16446c,color:#fff,stroke:#63b4fa
  classDef testing fill:#844115,color:#fff,stroke:#f0a44a
  class v16,v171,v172,v18 stable
  class next testing
```

图中 b1 即 beta.1，以此类推。1.7.1 在 beta/1.7 上打正式标签，到 1.7.2 才由 #8 整体合回 main。1.8.0 的 b1 至 b5 按合并先后排列，原发布时未单独打标签，后按下表“合入后”提交补发历史预发布版。

## 1.8.0 的实际合并顺序

每行第一父提交来自目标分支，第二父提交来自本轮工作分支。版本迭代线和 Git 合并线分别记录。

| 版本 / PR | 工作分支末提交 | 第一父提交 | 合入后 |
|---|---|---|---|
| [b1](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.1) · #31 | 491699e | 0a82693 | d52efe8 |
| [b2](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.2) · #28 | a88895e | d52efe8 | 00167d5 |
| [b3](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.3) · #32 | 560d69e | 00167d5 | 40459e5 |
| [b4](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.4) · #34 | aaa4f16 | 40459e5 | a51e963 |
| [b5](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.5) · #36 | bc2da9e | a51e963 | 5870e77 |
| 发布准备 · #37 | 8b816ba | 5870e77 | 7dcb651 |
| 正式归档 · #38 | 7dcb651 | 0a82693 | 4f6de80 |

1.8.1-beta.1 经 #40 合入 84c9da1，直接基于 4f6de80，分支为 `codex/v1.8.1-beta1-quality-settings`。正式下载仍指向 [1.8.0](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0)。


[1.8.1-beta.1 五档对照和复测](optimization/benchmarks.md#b6)
