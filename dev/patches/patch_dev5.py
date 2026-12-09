# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:220])
    s = s.replace(old, new)


old_steps = '''                boolean ok = switch (fwStep) {
                    case 0 -> screen.devClick("shot:dup");
                    case 1 -> screen.devClick("shot:del");
                    case 2 -> {
                        screen.devScrollEditor(200);
                        yield true;
                    }
                    case 3 -> screen.devClick("tgl:color");
                    case 4 -> screen.devClick("cp:open:0");
                    case 5 -> screen.devClick("cp:pal:1");
                    case 6 -> screen.devClick("cp:ok");
                    case 7 -> {
                        screen.devDragClip(0, 200);
                        yield true;
                    }
                    case 8 -> screen.devClick("f:DURATION:1");
                    case 9 -> screen.devAddPreset("text_love");
                    case 10 -> {
                        log("fw text type -> " + screen.devTypeKeys("TEXT", "你好"));
                        yield true;
                    }
                    default -> false;
                };
                log("fw step " + fwStep + " -> " + ok + " | " + screen.devSummary());
                fwStep++;
                if (fwStep == 8) {
                    shot(client, "fw_gui2.png");
                }
                if (fwStep > 11) {
                    shot(client, "fw_gui3.png");
                    phase = 3;
                }'''
new_steps = '''                boolean ok = switch (fwStep) {
                    case 0 -> screen.devClick("shot:dup");
                    case 1 -> screen.devClick("shot:del");
                    case 2 -> {
                        screen.devScrollEditor(200);
                        yield true;
                    }
                    case 3 -> screen.devClick("tgl:color");
                    case 4 -> {
                        boolean opened = screen.devClick("cp:open:0");
                        shot(client, "fw_picker.png");
                        yield opened;
                    }
                    case 5 -> screen.devClick("cp:pal:4");
                    case 6 -> screen.devClick("cp:pal:8");
                    case 7 -> screen.devClick("cp:ok");
                    case 8 -> {
                        screen.devDragClip(0, 200);
                        yield true;
                    }
                    case 9 -> screen.devClick("f:DURATION:1");
                    case 10 -> screen.devAddPreset("text_love");
                    case 11 -> {
                        log("fw text type -> " + screen.devTypeKeys("TEXT", "你好"));
                        yield true;
                    }
                    default -> false;
                };
                log("fw step " + fwStep + " -> " + ok + " | " + screen.devSummary());
                fwStep++;
                if (fwStep == 8) {
                    shot(client, "fw_gui2.png");
                }
                if (fwStep > 12) {
                    shot(client, "fw_gui3.png");
                    phase = 3;
                }'''
rep(old_steps, new_steps)

# show test: three screenshots over time
old_show = '''            case 1 -> {
                if (ticks > 30) {
                    shot(client, "fw_play1.png");
                    phase = 2;
                    ticks = 0;
                }
            }
            case 2 -> {
                if (ticks > 50) {
                    shot(client, "fw_play2.png");
                    log("fw show tracked=" + Runner.trackedCount() + " playing=" + ShowRunner.isPlaying());
                    done = true;
                }
            }'''
new_show = '''            case 1 -> {
                if (ticks > 30) {
                    shot(client, "fw_play1.png");
                    phase = 2;
                    ticks = 0;
                }
            }
            case 2 -> {
                if (ticks > 40) {
                    shot(client, "fw_play2.png");
                    phase = 3;
                    ticks = 0;
                }
            }
            case 3 -> {
                if (ticks > 60) {
                    shot(client, "fw_play3.png");
                    log("fw show tracked=" + Runner.trackedCount() + " playing=" + ShowRunner.isPlaying()
                            + " age=" + ShowRunner.age());
                    done = true;
                }
            }'''
rep(old_show, new_show)

io.open(p, 'w', encoding='utf-8').write(s)
print('dev show/color test updated')
