# ParticlePanel 1.8.0-beta.5 性能优化与色彩调校

对应 [Issue #35](https://github.com/jiaotianjian67/Particle_Panel/issues/35)，分**阶段 A（视觉等价的粒子减量）**、**色彩/亮度微调**与**阶段 B（零视觉变化的底层更新与提取提速）**三部分完成。

---

## 一、核心优化手段

### 阶段 A：视觉等价的粒子减量（`-Dparticlepanel.optV5A=true/false`）

1. **持久星头原地更新（`FireworkPhysicsEngine` + `Runner.spawnPersistentHead`）**
   - 原本每颗 `ActiveStar` 每个 client tick 新建 1 个 3-tick 寿命的 `Kind.HEAD` 粒子，低中负载每颗星同时叠 3 个星头，高负载则被迫通过 `headInterval=2/3` 跳帧。
   - 改为每颗活跃星体绑定 **1 个持久全亮星头**，每 tick 通过 `FireworkParticleAccess.particlepanel$updateHeadPos` 与 `FireworkQuadAccess.particlepanel$setVisuals` 原地更新位置、色彩、透明度与尺寸，并在 `removeStar()` / `clear()` 时即时回收，消除重复星头叠层与高负载跳帧卡顿。
2. **三维弧长距离采样 + 视距面积守恒 LOD + 尾段收敛**
   - `ActiveStar` 以真实三维位移 `trailAccum` 按弧长触发拖尾采样，消除低速下坠段与低拖尾族在同一坐标反复重叠重绘的无效粒子。
   - 距离摄像机超过 45 格后按 `distLod = min(2.1, 1 + (dist - 45) / 55)` 放宽拖尾间距并按 $\sqrt{\text{distLod}}$ 略放大单粒子尺寸维持屏幕发光面积不变；收紧末段接近透明的余烬寿命（×0.86）；镜头背向粒子降低不可见拖尾密度而保持物理/星头完整。
3. **升空尾焰与辅助特效间距校准（`ShowRunner` + `FireworkPhysicsEngine`）**
   - 迫击炮升空核心步长从 `0.105` 格校准为 `0.18` 格（持久领航段 `0.11 → 0.19` 格，核心半径略微放大保持 >45% 重叠连续无断点）；冲击波、烟尘与碎屑基数微调（`28→20`、`28→20`、`48→32`）并相应加大粒径补偿覆盖面积。

### 色彩亮度与饱和度调校（无过度泛光）

- 将着色器模式满光照坐标 `SHADER_FIREWORK_LIGHT` 从 `0x009000B0` 调整为 `0x00B000D0`（sky=11, block=13），在不触发 `block=15` 过曝白辉光的前提下明显提升夜景可视亮度；光影模式不透明度调至星头 `0.96` / 拖尾 `0.86`。
- 降低 `ColorUtil.vivid(..., 0.42 → 0.12)` 混白比例与非金粉彩色拖尾混米白比例（`0.35 → 0.14`），并将星头色度拉伸 `enhanceStarChroma` 从 `1.12` 提高到 `1.18`（配柔和峰值提升 `≤1.22×`），消除此前红/橙/金星体偏灰白的问题，保留干净无白晕的夜空对比。

### 阶段 B：零视觉变化的底层更新与提取提速（`-Dparticlepanel.optV5B=true/false`）

1. **`O(N)` 单趟 `ParticleGroup` 队列压缩更新（`ParticleGroupTickMixin`）**
   - 原版 `ParticleGroup.tickParticles()` 通过迭代器逐个 `Iterator.remove()` 清理过期粒子，在数万粒子同时衰减时触发高频数组搬移。改为 `size()` 定长单趟 `poll()` → tick → 存活则 `add()` 回队列、死亡则直接扣除 `ParticleLimit`，彻底消除退化搬移。
2. **单遍原生火花步进（`ParticleLightMixin` + `SingleQuadParticleMixin` + `DustParticleBaseMixin`）**
   - 在 `Runner.spawnTracked()` 替代每粒子分配 `new SparkMotion` + `ParticleStruct` 并将 `customTick()`（会先后触发原版 `move()` 与 `ParticleEx.customMove()` 的 `setPos` + 二次 `move()`）改为 `ParticleLightMixin.particlepanel$nativeTick()` 单遍更新，保留全部 9 类物理/冷却公式并同步更新 `DustParticleBase` 贴图帧（`DustSpriteAccess`）。
   - 加入零分配空区段检测 `particlepanel$isSegmentInAir`：仅以坐标区间查表（零 `Vec3`/`AABB` 分配），确认路径所在区块全是空气时直接推进坐标，非空区块自动回落原版 `move()` 地形碰撞。
3. **零分配粒子提取与层缓存（`ParticleExtractFast` + `QuadParticleRenderStateMixin`）**
   - 复写 `SingleQuadParticle.extract()` 头部复用渲染线程单实例 `Quaternionf` 暂存（消除每帧数万次 `new Quaternionf()`）。
   - 在 `QuadParticleRenderState.add()` 缓存上一层 `SingleQuadParticle.Layer → Storage` 查找结果，避免每粒子重复 `Map.computeIfAbsent` 与 lambda 分派。

---

## 二、同 JAR `1080p`（`PWT&TACS` + 编辑器打开 + 45 发固定压测）实测对比

固定随机种子 `734993`、同一窗口（`1920 × 1080`）、关闭垂直同步、保留 Sodium，统计固定高峰窗口（`ticks 130..250`）：

| 测试阶段 | 光影状态 | 开关配置 | 峰值 / 窗口均值粒子 | 平均 FPS | 中位帧时间 | p95 帧时间 | CPU 均值 | GPU 中位 / p95 |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| **beta.4 基线**（R1/R3 均值） | 关闭 | `optV5A=false` | 45,000 / 40,382 | **68.7 FPS** | 9.90 ms | 30.40 ms | 10.93 ms | 2.00 / 4.35 ms |
| **beta.5 仅阶段 A**（R2/R4/B0） | 关闭 | `optV5A=true, optV5B=false` | 35,701 / 27,297 | **114.8 FPS** | 6.92 ms | 19.55 ms | 5.43 ms | 1.34 / 3.58 ms |
| **beta.5 阶段 A+B**（B1/B2 均值） | 关闭 | `optV5A=true, optV5B=true` | **35,701 / 27,459** | **214.3 FPS** | **4.20 ms** | **9.99 ms** | **2.60 ms** | **1.04 / 2.28 ms** |
| **相对 beta.4 总提升（无光影）** | 关闭 | — | **-20.7% / -32.0%** | **+212%（3.12×）** | **-57.6%** | **-67.1%** | **-76.2%** | **-48% / -48%** |
| **beta.4 基线** | Iris (`iterationT+3.2.0`) | `optV5A=false` | 45,000 / 39,613 | **58.8 FPS** | 11.51 ms | 33.78 ms | 13.33 ms | 7.63 / 12.55 ms |
| **beta.5 仅阶段 A** | Iris (`iterationT+3.2.0`) | `optV5A=true, optV5B=false` | 34,541 / 27,097 | **80.1 FPS** | 9.86 ms | 23.91 ms | 8.93 ms | 7.43 / 12.73 ms |
| **beta.5 阶段 A+B** | Iris (`iterationT+3.2.0`) | `optV5A=true, optV5B=true` | **34,541 / 28,236** | **135.2 FPS** | **6.70 ms** | **13.63 ms** | **4.69 ms** | **7.18 / 8.46 ms** |
| **相对 beta.4 总提升（Iris 光影）** | Iris | — | **-23.2% / -28.7%** | **+130%（2.30×）** | **-41.8%** | **-59.7%** | **-64.8%** | **-5.9% / -32.6%** |

---

## 三、回归与一致性验证

- `./build.sh` 编译通过，产物 `dist/particlepanel-1.8.0-beta.5+26.1.2.jar`。
- `SparkMotionTest` 9 类粒子运动程序 × 180 ticks 对拍全部通过。
- `both` 自动化回归通过：`[AUTOTEST] fw validate -> ok=634 bad=0 total=634`、`finished, tracked=820`。
- `viewport` 自动化回归通过：`viewport test PASSED`（`fullbright=13699 / tracked=13739 / activeStars=397`、`cache FireworkScreen hits=1674`）。
- 无光影与 Iris（`iterationT+3.2.0.zip`）同帧压测截图对比：红/金/橙色星体饱和度与亮度清晰饱满分明，升空尾迹连续无断节，高光核心无过度白晕泛光。
