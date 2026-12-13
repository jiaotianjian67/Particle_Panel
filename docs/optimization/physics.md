# 烟花物理与碰撞

[专题索引](README.md) · [测试数据](benchmarks.md)

维护升空插值、星体运动与碰撞切换。粒子数量策略见 [粒子预算](particles.md)。

<a id="b1"></a>

## 1.8.0-beta.1 · [版本记录](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.1)

将爆炸初速、阻力与重力纳入逐发物理参数，统一演出与预览的参数来源。参考 [DynFirework](https://github.com/TianKong-y/DynFirework)。本节根据 [PR #31](https://github.com/jiaotianjian67/Particle_Panel/pull/31) 回溯，不补造基准数据。

<a id="b2"></a>

## 1.8.0-beta.2 · [版本记录](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.2)

| 场景 | 优化手段 |
| --- | --- |
| 烟花爆炸 | 用九类 Java `SparkMotion` 程序实现原有 ParticleEx 公式，移除演出热路径里的字符串格式化、解析、字节码生成和反射调用。阻力指数递推，保留表达式数值精度与粒子更新顺序。 |
| 单发升空 | 持久亮点和前段尾焰共用帧间插值，其后的余烬按每段三维距离布点。保留 26 tick 的升空时长和编排间隔。 |

爆炸保留 beta.1 的星体和拖尾采样、各类特效数量公式、寿命和亮度曲线，以及 45,000 粒子的全局安全上限。保留短寿命星头的重叠绘制。ParticleEx 继续处理原有渲染。爆炸粒子通常沿用原来的碰撞处理。只有移动包围盒连同两格余量所覆盖的已加载区段全是空气时，才直接采用本次位移。未知区段和非空区段沿用原碰撞。升空阶段使用独立的无碰撞运动更新。

感谢 [TianKong-y/DynFirework](https://github.com/TianKong-y/DynFirework)（GNU GPL-3.0）。ParticlePanel 1.8 系列参考了其烟花动力学和视觉设计，包括二次空气阻力、火星冷却以及分裂、噼啪与频闪。ParticlePanel 在 Java 中实现这些效果，运行仍依赖 AnotherColorBlock（ParticleEx）。

<a id="b3"></a>

## 1.8.0-beta.3 · [版本记录](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.3)

- **球形烟花**。在预设尺度和爆炸力度的基础上，整发速度再乘以 0.84–1.20 的系数。约 23% 火星进入内层，早期星头略大。内层补足球体初段的空隙，保留外层轮廓。
- 球形烟花的初始径向速度在当前尺度上降低 13%，同时略微减弱线性阻力，让展开慢下来并保留体积感。发射间距、升空时长、球形内层与烟花寿命沿用原设定。

<a id="b5"></a>

## 1.8.0-beta.5 · [版本记录](https://github.com/jiaotianjian67/Particle_Panel/releases/tag/v1.8.0-beta.5)

2. **单遍原生火花步进（`ParticleLightMixin` + `SingleQuadParticleMixin` + `DustParticleBaseMixin`）**
   - 在 `Runner.spawnTracked()` 替代每粒子分配 `new SparkMotion` + `ParticleStruct` 并将 `customTick()`（会先后触发原版 `move()` 与 `ParticleEx.customMove()` 的 `setPos` + 二次 `move()`）改为 `ParticleLightMixin.particlepanel$nativeTick()` 单遍更新，保留全部 9 类物理/冷却公式并同步更新 `DustParticleBase` 贴图帧（`DustSpriteAccess`）。
   - 加入零分配空区段检测 `particlepanel$isSegmentInAir`：仅以坐标区间查表（零 `Vec3`/`AABB` 分配），确认路径所在区块全是空气时直接推进坐标，非空区块自动回落原版 `move()` 地形碰撞。

**待验证**。直接更新位置后切回 move() 时碰撞框可能滞后。尚未在游戏内复现。对照条件见 [交接待办](../../HANDOFF.md)。
