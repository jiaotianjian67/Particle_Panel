# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\README.md'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:200])
    s = s.replace(old, new)


rep('''2. **烟花秀**：**152 个烟花预设**（45 个家族，含 5 个「文字烟花」），带缩略图库、可拖动时间线、
   颜色关键帧取色器与整场演出编辑器；烟花全部使用矢量速度 + 空气阻尼 + 重力加速度的拟真物理，
   1.3 起弹体更大、带烟尘与燃烧坠落物、升空明显加速，并可**一键导出命令方块结构**，按按钮复刻整场演出。''',
    '''2. **烟花秀**：**634 个烟花预设**（59 个家族 + 22 个节日 ×20 个专属预设），带缩略图库、可拖动时间线、
   颜色关键帧取色器与整场演出编辑器；烟花使用矢量速度 + 空气阻尼 + 重力加速度的拟真物理，带烟尘与燃烧坠落物。
3. **AI 编排**：设置总时长、主题、节日、密度、规模、图案占比、结尾齐射，一键生成整场烟花秀。
4. **新手教程**：首次打开自动显示 10 页图文教程，覆盖每个功能的用法。
5. **命令方块导出**：原版 `.nbt` 或 Litematica `.litematic`，自动复制召唤指令到剪贴板，按按钮复刻整场演出。''')
rep('- 本模组版本：**1.3.0**', '- 本模组版本：**1.4.0**')
rep('`particlepanel-1.3.0+26.1.2.jar`', '`particlepanel-1.4.0+26.1.2.jar`')
rep('## 4. 烟花秀（152 个预设）', '## 4. 烟花秀（634 个预设）')
rep('''合计 **45 个家族 × 2~5 种配色 = 152 个预设**。''',
    '''合计 **59 个家族 × 2~5 种配色 = 194 个常规预设**，再加 **22 个节日 × 20 个节日专属预设 = 440 个**，
总计 **634 个预设**。

新增的真实弹种（1.4）：十字裂变、鱼群、马尾、菱形、三角、音符、幽灵、降落伞、银蛇、地面礼花、多级爆、金粉、斜环、群星。
每个节日都有 20 个专属配色/文字预设，可在「节日」分类里用 `< 节日名 >` 切换。''')

# effect params in 4.3
rep('''- **尺寸**（0.3 ~ 3.0 倍）''', '''- **尺寸**（0.3 ~ 3.0 倍）
- **物理效果**：重力、闪烁、尾焰、碎屑、烟尘、金粉（0 ~ 2.5 倍，逐项可调）''')

# export section formats + clipboard
rep('''1. 把整场烟花压缩成一段 base64 数据（典型 500~3000 字符，远低于命令方块上限）；''',
    '''1. 选择格式：**原版结构 .nbt** 或 **Litematica 投影 .litematic**；
2. 把整场烟花压缩成一段 base64 数据（典型 500~3000 字符，远低于命令方块上限），并**自动复制召唤指令到剪贴板**；''')
rep('''2. 在 `config/particlepanel/exports/<结构名>/` 写入 `show.json`、`command.txt`、`README.txt` 和 `<结构名>.nbt`；
3. 单机时自动把结构写进当前存档的 `generated/minecraft/structure/<结构名>.nbt`，并刷新结构缓存。''',
    '''3. 在 `config/particlepanel/exports/<结构名>/` 写入 `show.json`、`command.txt`、`README.txt` 和结构文件；
4. 原版结构会写进当前存档的 `generated/minecraft/structure/<结构名>.nbt`；Litematica 会写进
   `schematics/<结构名>.litematic`，可直接在投影模组里加载。''')

# AI + tutorial section before 5
rep('''## 5. 性能与安全''', '''### 4.9 AI 编排与新手教程

点底部「**AI编排**」：

- **总时长**：10 秒 ~ 10 分钟；
- **主题**：浪漫 / 震撼 / 喜庆 / 梦幻 / 科技 / 自然；
- **节日**：无 + 22 个节日，选了节日后优先使用该节日的专属预设与文字；
- **密度 / 规模**：控制发数、间隔与弹体大小；
- **图案占比**：心形/星形/文字等图案类烟花的比例；
- **结尾齐射**：最后几秒密集放大招。

生成后仍是普通时间线，可继续拖动、改色、增删，再保存/导出/播放。
点底部「**教程**」（面板里的「帮助」也会打开）可随时重看 10 页新手教程，首次进入世界会自动打开一次。

## 5. 性能与安全''')

# source tree
rep('''│  │  ├─ ColorFrame               # 颜色关键帧数据''', '''│  │  ├─ ColorFrame               # 颜色关键帧数据
│  │  ├─ EffectParams             # 重力/闪烁/尾焰/碎屑/烟尘/金粉参数
│  │  ├─ Festival / FestivalPresets # 22 个节日 × 20 个节日预设
│  │  ├─ ShowGenerator            # AI 编排生成器''')
rep('''│  │  ├─ PanelScreen.java         # 粒子面板''', '''│  │  ├─ TutorialScreen.java      # 10 页新手教程
│  │  ├─ PanelScreen.java         # 粒子面板''')
rep('''│  │  ├─ FireworkScreen.java      # 烟花秀编辑器（缩略图库/时间线/取色器）''', '''│  │  ├─ FireworkScreen.java      # 烟花秀编辑器（库/时间线/取色器/AI/导出）''')

# counts in tree
rep('│  │  ├─ FireworkFamily           # 45 个烟花家族', '│  │  ├─ FireworkFamily           # 59 个烟花家族')
rep('│  │  ├─ FireworkRegistry         # 152 个预设注册表', '│  │  ├─ FireworkRegistry         # 634 个预设注册表')

# build/test
rep('# 产物：dist/particlepanel-1.3.0+26.1.2.jar', '# 产物：dist/particlepanel-1.4.0+26.1.2.jar')
rep('''-Dparticlepanel.autotest=fwexport  # 导出 → 放置结构 → 按按钮 → 客户端复刻的全链路测试''',
    '''-Dparticlepanel.autotest=fwexport  # 导出（NBT/Litematica/剪贴板）→ 放置结构 → 按钮复刻全链路
-Dparticlepanel.autotest=tutorial # 新手教程截图
-Dparticlepanel.autotest=fwnew    # 14 个新增真实弹种的逐发截图''')

# history
rep('''- **1.3.0**''', '''- **1.4.0**：新增 14 个真实弹种 / 42 个常规预设；新增 22 个节日 × 20 个节日预设（共 634）；
  每个镜头新增重力/闪烁/尾焰/碎屑/烟尘/金粉物理参数；新增 10 页新手教程（首次自动打开）；
  新增 AI 编排（时长/主题/节日/密度/规模/图案占比/齐射）；导出支持原版 .nbt 与 Litematica .litematic，
  并自动把召唤指令复制到剪贴板。
- **1.3.0**''')

io.open(p, 'w', encoding='utf-8').write(s)
print('README updated to 1.4')
