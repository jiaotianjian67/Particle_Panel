# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()

old = '''            case 1 -> {
                if (exportTicks == 2) {
                    Vec3 eye = client.player.getEyePosition();
                    Vec3 spot = eye.add(0, -22, 0);
                    int bx = (int) Math.floor(spot.x);
                    int by = (int) Math.floor(spot.y);
                    int bz = (int) Math.floor(spot.z);
                    exportOrigin = new double[]{bx + 0.5, by + 1.0, bz + 0.5};
                    server.execute(() -> {
                        var source = server.createCommandSourceStack()
                                .withPosition(new Vec3(exportOrigin[0], exportOrigin[1], exportOrigin[2] - 1.0))
                                .withSuppressedOutput();
                        try {
                            int result = server.getCommands().getDispatcher().execute(
                                    exportResult.command(), source);
                            log("export direct command result=" + result);
                        } catch (Exception e) {
                            log("export direct command exception: " + e);
                        }
                    });
                }
                if (exportTicks > 8) {
                    log("export direct tracked=" + com.particlepanel.panel.Runner.trackedCount());
                    shot(client, "fw_export_1.png");
                    com.particlepanel.panel.ShowRunner.stop();
                    com.particlepanel.panel.Runner.clearAll();
                    exportPhase = 2;
                    exportTicks = 0;
                }
            }'''
new = '''            case 1 -> {
                if (exportTicks == 2) {
                    Vec3 eye = client.player.getEyePosition();
                    Vec3 spot = eye.add(0, -22, 0);
                    int bx = (int) Math.floor(spot.x);
                    int by = (int) Math.floor(spot.y);
                    int bz = (int) Math.floor(spot.z);
                    exportOrigin = new double[]{bx + 0.5, by + 1.0, bz + 0.5};
                    server.execute(() -> {
                        var source = server.createCommandSourceStack().withSuppressedOutput();
                        try {
                            server.getCommands().getDispatcher().execute("reload", source);
                            log("export datapack reloaded");
                        } catch (Exception e) {
                            log("export reload exception: " + e);
                        }
                    });
                }
                if (exportTicks == 30) {
                    server.execute(() -> {
                        var source = server.createCommandSourceStack()
                                .withPosition(new Vec3(exportOrigin[0], exportOrigin[1], exportOrigin[2] - 1.0))
                                .withSuppressedOutput();
                        try {
                            int result = server.getCommands().getDispatcher().execute(
                                    exportResult.command(), source);
                            log("export direct command result=" + result + " cmd=" + exportResult.command());
                        } catch (Exception e) {
                            log("export direct command exception: " + e);
                        }
                    });
                }
                if (exportTicks > 42) {
                    log("export direct tracked=" + com.particlepanel.panel.Runner.trackedCount());
                    shot(client, "fw_export_1.png");
                    com.particlepanel.panel.ShowRunner.stop();
                    com.particlepanel.panel.Runner.clearAll();
                    exportPhase = 2;
                    exportTicks = 0;
                }
            }'''
if old not in s:
    raise SystemExit('phase1 block missing')
s = s.replace(old, new)
io.open(p, 'w', encoding='utf-8').write(s)
print('export test reload/function patched')
