# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()

# ensure the first-run tutorial does not interrupt automated tests
s = s.replace('''            client.options.pauseOnLostFocus = false;
            client.options.hideGui = true;''', '''            client.options.pauseOnLostFocus = false;
            client.options.hideGui = true;
            com.particlepanel.ui.TutorialState.markSeen();''')

start = s.find('                boolean ok = switch (fwStep) {')
end = s.find('                if (fwStep > 20) {')
if start < 0 or end < 0:
    raise SystemExit('fwui steps block missing')
end2 = s.find('}', s.find('}', end) + 1)

new = '''                boolean ok = switch (fwStep) {
                    case 0 -> screen.devClick("shot:dup");
                    case 1 -> screen.devClick("shot:del");
                    case 2 -> {
                        screen.devScrollEditor(200);
                        yield true;
                    }
                    case 3 -> screen.devClick("tgl:color");
                    case 4 -> screen.devClick("cp:open:0");
                    case 5 -> {
                        shot(client, "fw_picker.png");
                        yield true;
                    }
                    case 6 -> screen.devClick("cp:pal:4");
                    case 7 -> screen.devClick("cp:pal:8");
                    case 8 -> {
                        boolean ok2 = screen.devClick("cp:ok");
                        shot(client, "fw_gui2.png");
                        yield ok2;
                    }
                    case 9 -> {
                        screen.devDragClip(0, 200);
                        yield true;
                    }
                    case 10 -> screen.devClick("f:DURATION:1");
                    case 11 -> screen.devAddPreset("text_love");
                    case 12 -> {
                        log("fw text type -> " + screen.devTypeKeys("TEXT", "你好"));
                        yield true;
                    }
                    case 13 -> {
                        screen.devScrollEditor(-400);
                        yield true;
                    }
                    case 14 -> {
                        boolean cycled = screen.devClick("act:textcycle");
                        log("fw text cycle -> " + cycled);
                        yield cycled;
                    }
                    case 15 -> {
                        screen.devScrollEditor(400);
                        yield true;
                    }
                    case 16 -> screen.devClick("f:GRAV:1");
                    case 17 -> screen.devClick("f:DEBRIS:1");
                    case 18 -> screen.devClick("act:stash");
                    case 19 -> screen.devClick("act:stashload");
                    case 20 -> screen.devClick("act:export");
                    case 21 -> {
                        shot(client, "fw_export_choice.png");
                        yield true;
                    }
                    case 22 -> screen.devClick("exp:fmt:vanilla");
                    case 23 -> {
                        shot(client, "fw_export_dialog.png");
                        yield true;
                    }
                    case 24 -> screen.devClick("exp:close");
                    case 25 -> screen.devClick("act:ai");
                    case 26 -> {
                        shot(client, "fw_ai_dialog.png");
                        yield true;
                    }
                    case 27 -> screen.devClick("ai:generate");
                    case 28 -> {
                        shot(client, "fw_ai_result.png");
                        log("fw ai -> " + screen.devSummary());
                        yield true;
                    }
                    case 29 -> screen.devClick("act:tutorial");
                    case 30 -> {
                        shot(client, "fw_tutorial.png");
                        client.setScreen(null);
                        yield true;
                    }
                    default -> false;
                };
                log("fw step " + fwStep + " -> " + ok + " | " + screen.devSummary());
                fwStep++;
                if (fwStep > 31) {
                    phase = 3;
                }
            }
'''
s = s[:start] + new + s[end2 + 1:]
io.open(p, 'w', encoding='utf-8').write(s)
print('fwui steps rewritten')
