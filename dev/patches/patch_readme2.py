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
   颜色关键帧取色器与整场演出编辑器；烟花全部使用矢量速度 + 空气阻尼 + 重力加速度的拟真物理。''',
    '''2. **烟花秀**：**152 个烟花预设**（45 个家族，含 5 个「文字烟花」），带缩略图库、可拖动时间线、
   颜色关键帧取色器与整场演出编辑器；烟花全部使用矢量速度 + 空气阻尼 + 重力加速度的拟真物理，
   1.3 起弹体更大、带烟尘与燃烧坠落物、升空明显加速，并可**一键导出命令方块结构**，按按钮复刻整场演出。''')

rep('- 运行环境：**客户端**（`environment: client`，专用服务器不会加载）',
    '- 运行环境：**客户端 + 服务端通用**（`environment: "*"`；单机/联机均可，服务端提供 `/ppanelplay` 供命令方块复刻）')
rep('- 本模组版本：**1.2.0**', '- 本模组版本：**1.3.0**')
rep('`particlepanel-1.2.0+26.1.2.jar`', '`particlepanel-1.3.0+26.1.2.jar`')

# 4.1 bigger shells paragraph
rep('''所有烟花都按真实弹种设计：''',
    '''1.3 的弹体整体放大约 1.35 倍（牡丹/菊花等直径约 16~20 格），并新增**烟尘云**、**燃烧坠落物**、
**爆心闪光**与**加速升空火箭**；所有烟花都按真实弹种设计：''')

# 4.2 timeline label + duration
rep('''- **拖动色块**：按住左右拖 = 改时间（自动重新排序）；
- **拖动右边缘**：按住色块右侧 6px 拖动 = 改这一发的持续时长（0.5 秒 ~ 40 秒）；
- 单击选中镜头；标题栏 `复制` / `删除`；`−` / `+` 缩放时间显示范围；
- 红色竖线是播放头。''',
    '''- 每个色块上显示的是**该发持续时间**（如「时长 6.5s 牡丹·红」），不是起始秒数；标题栏也会显示选中镜头的时长；
- **拖动色块**：按住左右拖 = 改时间（自动重新排序）；
- **拖动右边缘**：按住色块右侧 6px 拖动 = 改这一发的持续时长（0.5 秒 ~ 40 秒）；
- 单击选中镜头；标题栏 `复制` / `删除` / `预览` / `暂存` / `恢复`；`−` / `+` 缩放时间显示范围；
- 红色竖线是播放头。''')

# 4.3 duration text
rep('''- **时长**：这一发的粒子寿命，`自动` = 预设默认；拖动时间线右边缘等价于此项''',
    '''- **时长**：这一发的粒子寿命，`自动` = 预设默认；拖动时间线右边缘等价于此项
- 时间轴上的标签统一显示「时长 X 秒」，方便按持续时间排节目''')

# insert stash + export sections before 4.6
rep('''### 4.6 制作一场烟花秀的推荐流程''', '''### 4.6 预览与暂存

- **预览**：播放整场；播放结束（非循环）时会**自动把当前时间线暂存**到 `config/particlepanel/stash.json`；
- **暂存**：手动把当前时间线写入暂存槽（不会覆盖命名存档）；
- **恢复**：读取暂存槽，回到上次预览/暂存时的版本，适合改坏了快速回滚；
- 暂存与命名存档（`shows/<名字>.json`）互不影响。

### 4.7 导出命令方块结构（按钮复刻）

点底部「**导出**」后，模组会：

1. 把整场烟花压缩成一段 base64 数据（典型 500~3000 字符，远低于命令方块上限）；
2. 在 `config/particlepanel/exports/<结构名>/` 写入 `show.json`、`command.txt`、`README.txt` 和 `<结构名>.nbt`；
3. 单机时自动把结构写进当前存档的 `generated/minecraft/structure/<结构名>.nbt`，并刷新结构缓存。

使用方法：

1. 游戏里执行 `/place template minecraft:<结构名>`（或用结构方块加载 `<结构名>`）；
2. 结构包含一个**石质按钮 + 命令方块 + 底座**，按下按钮；
3. 命令方块执行 `/ppanelplay <数据>`，服务端把整场演出广播给所有安装 ParticlePanel 的客户端，**完整复刻**（含图案、文字、颜色、坠落物）。

> 要求：**服务端**安装 ParticlePanel（提供 `/ppanelplay`，权限等级 2，命令方块可执行）；
> **客户端**安装 ParticlePanel + AnotherColorBlock。纯原版客户端看不到粒子。
> 结构放在任意位置均可，烟花以命令方块位置为原点；联机时把 `exports` 里的结构文件放到服务器的
> `world/generated/minecraft/structure/` 下即可。

### 4.8 制作一场烟花秀的推荐流程''')

# performance numbers
rep('- 烟花秀每发约 **700~1300** 个粒子（含闪光/余烬/火花层）；30 发/45 秒的演出同时在场上万，开销可控。',
    '- 烟花秀每发约 **900~1800** 个粒子（含主星/闪光/烟尘/坠落物）；30 发/45 秒的演出同时在场上万，开销可控。')

# physics table
rep('| 主星速度 | `vx = K·dx·D^t` | `K=3.0`，`D=0.72`（约 10 倍膨胀后饱和） |',
    '| 主星速度 | `vx = K·dx·D^t` | `K=3.0`，`D=0.72`（约 10 倍膨胀后饱和） |\n| 弹体尺寸 | 预设半径 × 1.35 | 普通 7~9 格，文字约 24 格宽 |\n| 烟尘 | 慢速、长寿命、上浮 | 36 粒 / 约 4.5 秒 |\n| 坠落物 | 低速 + 大重力 + 长寿命 + 风漂移 | 约 120 粒，寿命约主星 2 倍 |')

# source tree additions
rep('''│  │  ├─ ColorFrame               # 颜色关键帧数据''',
    '''│  │  ├─ ColorFrame               # 颜色关键帧数据
│  │  ├─ ShowCodec                # 烟花秀 JSON / gzip / base64 编解码（服务端可用）
│  │  ├─ CommandExport            # 命令方块结构导出（NBT 生成 + 存档写入）''')
rep('''│  ├─ ui/
│  │  ├─ PanelScreen.java         # 粒子面板''',
    '''│  ├─ net/
│  │  └─ ShowPayload.java         # 服务端 → 客户端整场演出数据包
│  ├─ ParticlePanelMain.java      # 通用入口：数据包注册 + /ppanelplay 命令
│  ├─ ui/
│  │  ├─ PanelScreen.java         # 粒子面板''')

# build/autotest
rep('''# 产物：dist/particlepanel-1.2.0+26.1.2.jar''', '''# 产物：dist/particlepanel-1.3.0+26.1.2.jar''')
rep('''-Dparticlepanel.autotest=fwphys    # 弹道物理测量（逐 tick 记录粒子扩散）''',
    '''-Dparticlepanel.autotest=fwphys    # 弹道物理测量（逐 tick 记录粒子扩散）
-Dparticlepanel.autotest=fwcmdtest # 验证 ParticleEx 命令参数
-Dparticlepanel.autotest=fwexport  # 导出 → 放置结构 → 按按钮 → 客户端复刻的全链路测试''')

# limitations
rep('''- 升空是视觉模拟的加速火箭 + 尾焰，不是完整的弹道/引信物理。''',
    '''- 升空是视觉模拟的加速火箭 + 尾焰，不是完整的弹道/引信物理。
- 命令方块导出依赖 ParticlePanel 在服务端提供 `/ppanelplay`，并且客户端需要安装 ParticlePanel + ParticleEx；
  原版客户端看不到导出的烟花。''')

# history
rep('''## 10. 版本历史

- **1.2.0**''', '''## 10. 版本历史

- **1.3.0**：弹体再放大约 1.35 倍；新增烟尘云、燃烧坠落物、风漂移；升空改为 26 tick 三段加速并真正从地面起飞，
  爆炸更高更远；时间轴标签改为显示持续时长并新增选中镜头信息；新增预览后自动暂存 / 手动暂存 / 恢复；
  新增一键导出命令方块结构（按钮 + `/ppanelplay` 服务端广播，完整复刻整场演出），模组改为客户端 + 服务端通用。
- **1.2.0**''')

io.open(p, 'w', encoding='utf-8').write(s)
print('README updated')
