# 粒子预算与生命周期

[专题索引](README.md) · [测试数据](benchmarks.md)

分开记录生成量、存活量和回收成本。星头数量相同也可能出现尾迹密度差异。

<a id="b2"></a>

## 1.8.0-beta.2 · [版本记录](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.2)

| 场景 | 优化手段 |
| --- | --- |
| 粒子和时间线 | 全亮标记移到粒子字段，过期粒子和星体用尾交换回收。按已排序的镜头索引触发事件，复用时间线轨道数组和未变化的 3D 轨迹顶点。每条轨迹保留原有 18 段线，并合为一次向 Gizmo 收集器提交。 |

异步预计算适合在爆炸前准备预设形状、方向和预览图集。当前测到的主要开销来自活跃粒子逐帧可见性判断及顶点准备。把生成粒子的调用移到后台无法消除这部分工作，也可能和 Minecraft 的粒子队列、世界状态及渲染阶段冲突。

<a id="b3"></a>

## 1.8.0-beta.3 · [版本记录](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.3)

- **高负载**。跟踪粒子达到 14,000 或 24,000 时，分别错开普通星头的两 tick 或三 tick 更新，保留首帧、已有星头的三 tick 寿命和频闪路径。把每颗火星同一 tick 的尾焰颜色和寿命计算移到采样循环外，减少重复计算。
- 优先复用 Minecraft 维护的已加载空区段索引。查不到的区域仍用既有区段和碰撞查询。烟花烟尘物品参数按精确 RGB 和浮点尺寸复用，继续使用原粒子渲染实现。

<a id="b5"></a>

## 1.8.0-beta.5 · [版本记录](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.5)

### 阶段 A：减少重复粒子，目标是接近原观感（`-Dparticlepanel.optV5A=true/false`）

1. **持久星头原地更新（`FireworkPhysicsEngine` + `Runner.spawnPersistentHead`）**
   - 原本每颗 `ActiveStar` 每个 client tick 新建 1 个 3-tick 寿命的 `Kind.HEAD` 粒子，低中负载每颗星同时叠 3 个星头，高负载则被迫通过 `headInterval=2/3` 跳帧。
   - 改为每颗活跃星体绑定 **1 个持久全亮星头**，每 tick 通过 `FireworkParticleAccess.particlepanel$updateHeadPos` 与 `FireworkQuadAccess.particlepanel$setVisuals` 原地更新位置、色彩、透明度与尺寸，并在 `removeStar()` / `clear()` 时即时回收，消除重复星头叠层与高负载跳帧卡顿。
2. **三维弧长距离采样 + 视距面积守恒 LOD + 尾段收敛**
   - `ActiveStar` 以真实三维位移 `trailAccum` 按弧长触发拖尾采样，消除低速下坠段与低拖尾族在同一坐标反复重叠重绘的无效粒子。
   - 距离摄像机超过 45 格后按 `distLod = min(2.1, 1 + (dist - 45) / 55)` 放宽拖尾间距并按 $\sqrt{\text{distLod}}$ 略放大单粒子尺寸维持屏幕发光面积不变；收紧末段接近透明的余烬寿命（×0.86）；镜头背向粒子降低不可见拖尾密度而保持物理/星头完整。
3. **升空尾焰与辅助特效间距校准（`ShowRunner` + `FireworkPhysicsEngine`）**
   - 迫击炮升空核心步长从 `0.105` 格校准为 `0.18` 格（持久领航段 `0.11 → 0.19` 格，核心半径略微放大保持 >45% 重叠连续无断点）；冲击波、烟尘与碎屑基数微调（`28→20`、`28→20`、`48→32`）并相应加大粒径补偿覆盖面积。

1. **`O(N)` 单趟 `ParticleGroup` 队列压缩更新（`ParticleGroupTickMixin`）**
   - 原版 `ParticleGroup.tickParticles()` 通过迭代器逐个 `Iterator.remove()` 清理过期粒子，在数万粒子同时衰减时触发高频数组搬移。改为 `size()` 定长单趟 `poll()` → tick → 存活则 `add()` 回队列、死亡则直接扣除 `ParticleLimit`，彻底消除退化搬移。

<a id="b6"></a>

## 1.8.1-beta.1 · [版本记录](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.1-beta.1)

大球体的表面积增长很快。按扩散倍率给球形主波补星，最多额外 120 颗。保留约 23% 内层星，沿黄金角球面方向序列分散抽取，减少外层连续缺口。没有提高亮度、加辉光或新增视野外剔除。沿用原距离采样和全场 45,000 安全上限。

每颗星每游戏刻的普通尾迹受独立上限约束，实际数量还取决于移动距离和尾迹倍率。下表星数示例按基础 100 颗、扩散倍率 1.30 计算。

[五档与帧时间对照](benchmarks.md#b6)
