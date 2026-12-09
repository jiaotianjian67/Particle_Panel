# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()

if 'wheeltest' not in s:
    s = s.replace('''        if (MODE.equals("fwnew")) {
            newFamilyTour(client);
            return;
        }''', '''        if (MODE.equals("fwnew")) {
            newFamilyTour(client);
            return;
        }
        if (MODE.equals("wheeltest")) {
            wheelTest(client);
            return;
        }''')
    method = '''
    private static void wheelTest(Minecraft client) {
        if (ticks > 60 && client.screen == null) {
            client.setScreen(new com.particlepanel.ui.FireworkScreen());
            phase = 1;
            ticks = 0;
            return;
        }
        if (phase == 1 && ticks > 20 && client.screen instanceof com.particlepanel.ui.FireworkScreen screen) {
            int before = screen.devEditorScroll();
            screen.mouseScrolled(300, 150, 0, -3);
            log("wheel test editor " + before + " -> " + screen.devEditorScroll()
                    + " timelineOffset=" + screen.devSummary());
            int before2 = screen.devEditorScroll();
            screen.mouseScrolled(420, 220, 0, -3);
            log("wheel test editor2 " + before2 + " -> " + screen.devEditorScroll());
            done = true;
        }
    }

'''
    idx = s.rfind('}')
    s = s[:idx] + method + s[idx:]
    io.open(p, 'w', encoding='utf-8').write(s)
    print('wheel mode added')
