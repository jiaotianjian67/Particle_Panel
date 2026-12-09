# -*- coding: utf-8 -*-
import io

# add devAddPreset to FireworkScreen
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()
if 'devAddPreset' not in s:
    s = s.replace('''    /** Development helper: exercises the real keyboard input path for a field. */''',
                  '''    /** Development helper: add a preset by id (bypasses the category scroll). */
    public boolean devAddPreset(String presetId) {
        FireworkPreset preset = FireworkRegistry.byId(presetId);
        if (preset == null) {
            return false;
        }
        addShot(preset);
        return true;
    }

    /** Development helper: exercises the real keyboard input path for a field. */''')
    io.open(p, 'w', encoding='utf-8').write(s)
    print('devAddPreset added')

# rewrite fwui phases
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()

start = s.find('    private static void fireworkUiTest(Minecraft client) {')
end = s.find('    private static void fireworkShowTest(Minecraft client) {')
if start < 0 or end < 0:
    raise SystemExit('fwui block not found')

new_block = '''    private static int fwStep;

    private static void fireworkUiTest(Minecraft client) {
        switch (phase) {
            case 0 -> {
                if (ticks > 60) {
                    client.setScreen(new PanelScreen());
                    phase = 6;
                    ticks = 0;
                }
            }
            case 6 -> {
                if (ticks > 5) {
                    PanelScreen panel = client.screen instanceof PanelScreen p ? p : null;
                    boolean clicked = panel != null && panel.devClick("act:fireworks");
                    log("fw open from panel -> clicked=" + clicked + " screen=" + client.screen.getClass().getSimpleName());
                    phase = 1;
                    ticks = 0;
                }
            }
            case 1 -> {
                if (ticks > 25) {
                    shot(client, "fw_gui.png");
                    FireworkScreen screen = fireworkScreen(client);
                    log("fw ui summary " + (screen == null ? "no-screen" : screen.devSummary()));
                    if (screen != null) {
                        screen.devAddPreset("peony_red");
                        screen.devAddPreset("heart_red");
                    }
                    phase = 2;
                    ticks = 0;
                    fwStep = 0;
                }
            }
            case 2 -> {
                if (ticks < 2) {
                    return;
                }
                ticks = 0;
                FireworkScreen screen = fireworkScreen(client);
                if (screen == null) {
                    phase = 3;
                    return;
                }
                boolean ok = switch (fwStep) {
                    case 0 -> screen.devClick("shot:dup");
                    case 1 -> screen.devClick("shot:del");
                    case 2 -> screen.devClick("tgl:color");
                    case 3 -> screen.devClick("cp:open:0");
                    case 4 -> screen.devClick("cp:pal:1");
                    case 5 -> screen.devClick("cp:pal:4");
                    case 6 -> screen.devClick("cp:ok");
                    case 7 -> {
                        screen.devDragClip(0, 60);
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
                }
            }
            case 3 -> {
                if (ticks > 10) {
                    FireworkScreen screen = fireworkScreen(client);
                    if (screen != null) {
                        log("fw save -> " + screen.devClick("act:save"));
                        log("fw play -> " + screen.devClick("act:play"));
                    }
                    phase = 4;
                    ticks = 0;
                }
            }
            case 4 -> {
                if (ticks > 20) {
                    log("fw playing=" + ShowRunner.isPlaying() + " age=" + ShowRunner.age());
                    client.setScreen(null);
                    phase = 5;
                    ticks = 0;
                }
            }
            case 5 -> {
                if (ticks > 30) {
                    shot(client, "fw_show1.png");
                    phase = 7;
                    ticks = 0;
                }
            }
            case 7 -> {
                if (ticks > 50) {
                    shot(client, "fw_show2.png");
                    log("fw show tracked=" + Runner.trackedCount() + " playing=" + ShowRunner.isPlaying());
                    done = true;
                }
            }
            default -> {
            }
        }
    }

'''
s = s[:start] + new_block + s[end:]
io.open(p, 'w', encoding='utf-8').write(s)
print('fwui rewritten')
