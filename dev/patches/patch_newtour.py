# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()

if 'fwnew' not in s:
    s = s.replace('''        if (MODE.equals("tutorial")) {
            tutorialTest(client);
            return;
        }''', '''        if (MODE.equals("tutorial")) {
            tutorialTest(client);
            return;
        }
        if (MODE.equals("fwnew")) {
            newFamilyTour(client);
            return;
        }''')

    method = '''
    private static final String[] NEW_FAMILIES = {
            "crossette_red_gold", "fish_cyan", "horsetail_gold", "diamond_white",
            "triangle_red", "note_purple_cyan", "ghost_white", "parachute_white",
            "serpent_silver", "mine_orange", "multi_break_red_gold", "glitter_gold",
            "tilt_ring_red_blue", "swarm_gold"
    };
    private static int newTourIndex;
    private static int newTourTicks;

    /** Visual check of the 14 new shell families added in 1.4. */
    private static void newFamilyTour(Minecraft client) {
        if (client.player == null) {
            return;
        }
        if (newTourIndex >= NEW_FAMILIES.length) {
            done = true;
            return;
        }
        if (newTourTicks == 0) {
            String id = NEW_FAMILIES[newTourIndex];
            FireworkPreset preset = FireworkRegistry.byId(id);
            if (preset != null) {
                Vec3 eye = client.player.getEyePosition();
                Vec3 look = client.player.getLookAngle();
                double[] pos = {eye.x + look.x * 22.0, eye.y + look.y * 22.0, eye.z + look.z * 22.0};
                Runner.clearAll();
                Runner.spawnSceneAt(preset.buildScene(1.0, client.player.getYRot()), pos, client);
            }
            newTourTicks = 1;
            return;
        }
        newTourTicks++;
        if (newTourTicks > 24) {
            shot(client, "fwnew_" + NEW_FAMILIES[newTourIndex] + ".png");
            newTourIndex++;
            newTourTicks = 0;
        }
    }

'''
    idx = s.rfind('}')
    s = s[:idx] + method + s[idx:]
    io.open(p, 'w', encoding='utf-8').write(s)
    print('new family tour added')
else:
    print('already')
