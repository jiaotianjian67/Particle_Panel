# -*- coding: utf-8 -*-
import io, re

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()

start = s.find('                if (preset.id.equals("peony_red")) {')
end = s.find('                for (Scene candidate : java.util.List.of(scene, extended)) {')
if start < 0 or end < 0:
    raise SystemExit('diagnostic block not found')
s = s[:start] + s[end:]
io.open(p, 'w', encoding='utf-8').write(s)
print('diagnostic logging removed')
