# -*- coding: utf-8 -*-
import io

# 1) devTypeKeys on FireworkScreen
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()
if 'devTypeKeys' not in s:
    s = s.replace('''    /** Development helper: move a clip by ticks through the drag path. */''',
                  '''    /** Development helper: exercises the real keyboard input path for a field. */
    public String devTypeKeys(String field, String text) {
        startEdit(field);
        for (char c : text.toCharArray()) {
            charTyped(new CharacterEvent(c));
        }
        keyPressed(new KeyEvent(KEY_ENTER, 0, 0));
        return field + " done";
    }

    /** Development helper: move a clip by ticks through the drag path. */''')
    io.open(p, 'w', encoding='utf-8').write(s)
    print('devTypeKeys added')

# 2) DevAutoTest updates
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()

old_validate = '''                for (Layer layer : scene.layers) {
                    if (layer.customSeeds == null || layer.customSeeds.isEmpty()) {
                        throw new RuntimeException("no seeds");
                    }
                    for (Seed seed : layer.customSeeds) {
                        if (!Double.isFinite(seed.x()) || !Double.isFinite(seed.y()) || !Double.isFinite(seed.z())) {
                            throw new RuntimeException("NaN seed");
                        }
                    }
                    if (layer.customExpr == null || layer.customExpr.isBlank()) {
                        throw new RuntimeException("no expression");
                    }
                    com.noone.particleex.util.ExpressionUtil.parse(layer.customExpr);
                }'''
new_validate = '''                Scene extended = preset.buildScene(1.25, 35.0, "测试Text",
                        java.util.List.of(new com.particlepanel.panel.ColorFrame(0f, 0xFF3355),
                                new com.particlepanel.panel.ColorFrame(0.6f, 0x33FFCC)), 1.35);
                for (Scene candidate : java.util.List.of(scene, extended)) {
                    for (Layer layer : candidate.layers) {
                        if (layer.customSeeds == null || layer.customSeeds.isEmpty()) {
                            throw new RuntimeException("no seeds");
                        }
                        for (Seed seed : layer.customSeeds) {
                            if (!Double.isFinite(seed.x()) || !Double.isFinite(seed.y()) || !Double.isFinite(seed.z())) {
                                throw new RuntimeException("NaN seed");
                            }
                        }
                        if (layer.customExpr == null || layer.customExpr.isBlank()) {
                            throw new RuntimeException("no expression");
                        }
                        com.noone.particleex.util.ExpressionUtil.parse(layer.customExpr);
                    }
                }'''
if old_validate not in s:
    raise SystemExit('validate block not found')
s = s.replace(old_validate, new_validate)

# extend show roundtrip with the new fields
old_store = '''        Show probe = Show.sample();
        probe.name = "__fwtest";'''
new_store = '''        Show probe = Show.sample();
        probe.name = "__fwtest";
        if (!probe.shots.isEmpty()) {
            Shot probeShot = probe.shots.get(0);
            probeShot.duration = 160;
            probeShot.spreadX = 3;
            probeShot.spreadY = 2;
            probeShot.text = "HELLO";
            probeShot.colorFrames.add(new com.particlepanel.panel.ColorFrame(0f, 0xFF3355));
            probeShot.colorFrames.add(new com.particlepanel.panel.ColorFrame(0.8f, 0xFFD700));
        }'''
if old_store not in s:
    raise SystemExit('store block not found')
s = s.replace(old_store, new_store)

# richer fwui interactions
old_phase2 = '''            case 2 -> {
                if (ticks > 25) {
                    shot(client, "fw_gui2.png");
                    FireworkScreen screen = fireworkScreen(client);
                    log("fw ui after " + (screen == null ? "no-screen" : screen.devSummary()));
                    if (screen != null) {
                        log("fw dup -> " + screen.devClick("shot:dup"));
                        log("fw del -> " + screen.devClick("shot:del"));
                        log("fw save -> " + screen.devClick("act:save"));
                        log("fw load -> " + screen.devClick("act:load"));
                        log("fw dlg close -> " + screen.devClick("dlg:close"));
                        log("fw play -> " + screen.devClick("act:play"));
                    }
                    phase = 3;
                    ticks = 0;
                }
            }'''
new_phase2 = '''            case 2 -> {
                if (ticks > 25) {
                    shot(client, "fw_gui2.png");
                    FireworkScreen screen = fireworkScreen(client);
                    log("fw ui after " + (screen == null ? "no-screen" : screen.devSummary()));
                    if (screen != null) {
                        log("fw dup -> " + screen.devClick("shot:dup"));
                        log("fw del -> " + screen.devClick("shot:del"));
                        log("fw color -> " + screen.devClick("tgl:color"));
                        log("fw picker open -> " + screen.devClick("cp:open:0"));
                        log("fw palette -> " + screen.devClick("cp:pal:1"));
                        log("fw picker ok -> " + screen.devClick("cp:ok"));
                        screen.devDragClip(0, 60);
                        log("fw drag -> " + screen.devSummary());
                        log("fw duration -> " + screen.devClick("f:DURATION:1") + " " + screen.devClick("f:DURATION:1"));
                        for (int i = 0; i < 7; i++) {
                            screen.devClick("cat:next");
                        }
                        log("fw text add -> " + screen.devClickPrefix("fw:"));
                        log("fw text type -> " + screen.devTypeKeys("TEXT", "你好"));
                        log("fw save -> " + screen.devClick("act:save"));
                        log("fw load -> " + screen.devClick("act:load"));
                        log("fw play -> " + screen.devClick("act:play"));
                    }
                    phase = 3;
                    ticks = 0;
                }
            }'''
if old_phase2 not in s:
    raise SystemExit('fwui phase2 block not found')
s = s.replace(old_phase2, new_phase2)

io.open(p, 'w', encoding='utf-8').write(s)
print('dev tests updated')
