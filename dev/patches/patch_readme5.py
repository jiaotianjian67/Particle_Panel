# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\README.md'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:200])
    s = s.replace(old, new)


rep('- 本模组版本：**1.5.0**', '- 本模组版本：**1.6.0**')
rep('`particlepanel-1.5.0+26.1.2.jar`', '`particlepanel-1.6.0+26.1.2.jar`')
rep('# 产物：dist/particlepanel-1.5.0+26.1.2.jar', '# 产物：dist/particlepanel-1.6.0+26.1.2.jar')

rep('''2. **烟花秀**：**634 个烟花预设**（59 个家族 + 22 个节日 ×20 个专属预设），默认**尺寸 3 / 全亮配色 / 3D 立体图案**，''',
    '''2. **烟花秀**：**634 个烟花预设**（59 个家族 + 22 个节日 ×20 个专属预设），默认**尺寸 3 / 全亮配色 / 柏林噪声扰动**，''')

# add a short 1.6 polish paragraph in 4.1
rep('''1.3 的弹体整体放大约 1.35 倍''', '''1.6 进一步提亮并加入噪声：颜色按同色系拉满亮度、主星几乎不衰减；星点速度和颜色带柏林噪声扰动，
图案不再像复制粘贴；文字点阵加噪并随机丢弃少量点，网格感更弱；平面图案改为轻微弧面，不再叠三层。

1.3 的弹体整体放大约 1.35 倍''')

# AI section add durations
rep('''生成时会检查同一时段的其他烟花，自动挑选不重叠的 X/Y/Z，尽量避免互相遮挡；生成后仍是普通时间线，可继续拖动、改色、增删。''',
    '''生成时会检查同一时段的其他烟花，自动挑选不重叠的 X/Y/Z；每发的**时间、持续时长、是否升空、散布都是随机**的，
不会出现整场时间/时长完全一样。生成后仍是普通时间线，可继续拖动、改色、增删。''')

# export section: file picker
rep('''1. 选择格式：**原版结构 .nbt** 或 **Litematica 投影 .litematic**，并可填写自定义导出目录；''',
    '''1. 选择格式：**原版结构 .nbt** 或 **Litematica 投影 .litematic**；导出目录可直接输入，也可点「浏览…」打开文件选择器；''')

# history
rep('''- **1.5.0**''', '''- **1.6.0**：全面提亮（同色系拉满亮度、主星衰减几乎为 0、闪烁最低保留 55% 不闪黑）；
  星点速度/颜色加入柏林噪声，文字点阵加噪并随机丢弃点，降低网格感；平面图案去掉三层叠厚，改为轻微弧面；
  放射状散开的每个粒子有独立速度扰动；AI 生成的时间/时长/升空/散布全部随机；导出目录支持「浏览…」文件选择器。
- **1.5.0**''')

io.open(p, 'w', encoding='utf-8').write(s)
print('README 1.6 updated')
