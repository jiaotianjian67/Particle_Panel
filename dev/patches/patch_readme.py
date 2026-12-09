# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\README.md'
s = io.open(p, encoding='utf-8').read()
old = '''更多截图见 ：（44 种烟花一览）、、
（自定义颜色）、（时间线特写）、（粒子面板）。'''
new = '''更多截图见 `screenshots/`：`fireworks_gallery.png`（44 种烟花一览）、`fireworks_presets_1/2.png`、
`fireworks_color.png`（自定义颜色）、`fireworks_timeline.png`（时间线特写）、`panel.png`（粒子面板）。'''
if old not in s:
    raise SystemExit('broken block not found')
s = s.replace(old, new)
io.open(p, 'w', encoding='utf-8').write(s)
print('fixed preview links')
