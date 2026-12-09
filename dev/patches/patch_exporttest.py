# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()

if 'fwexport' not in s:
    s = s.replace('''        if (MODE.equals("fwcmdtest")) {
            particleCommandTest(client);
            return;
        }''', '''        if (MODE.equals("fwcmdtest")) {
            particleCommandTest(client);
            return;
        }
        if (MODE.equals("fwexport")) {
            fireworkExportTest(client);
            return;
        }''')

    method = '''
    private static com.particlepanel.panel.CommandExport.Result exportResult;
    private static int exportPhase;
    private static int exportTicks;

    /** End-to-end test: export, replay via /ppanelplay, place the structure and press its button. */
    private static void fireworkExportTest(Minecraft client) {
        if (client.player == null || client.getSingleplayerServer() == null) {
            return;
        }
        var server = client.getSingleplayerServer();
        exportTicks++;
        switch (exportPhase) {
            case 0 -> {
                if (exportTicks > 70) {
                    exportResult = com.particlepanel.panel.CommandExport.export(
                            com.particlepanel.panel.Show.sample(), client);
                    log("export result ok=" + exportResult.ok() + " msg=" + exportResult.message()
                            + " name=" + exportResult.name() + " cmdLen=" + exportResult.command().length()
                            + " nbt=" + exportResult.nbtPath());
                    for (String line : exportResult.lines()) {
                        log("export line: " + line);
                    }
                    exportPhase = 1;
                    exportTicks = 0;
                }
            }
            case 1 -> {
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
                    exportPhase = 2;
                    exportTicks = 0;
                }
            }
            case 2 -> {
                if (exportTicks == 2) {
                    int bx = (int) Math.floor(exportOrigin[0]);
                    int by = (int) Math.floor(exportOrigin[1]);
                    int bz = (int) Math.floor(exportOrigin[2]);
                    server.execute(() -> {
                        try {
                            server.getStructureManager().onResourceManagerReload(server.getResourceManager());
                        } catch (Throwable t) {
                            log("export structure reload failed: " + t);
                        }
                        var source = server.createCommandSourceStack().withSuppressedOutput();
                        String place = "place template minecraft:" + exportResult.name() + " "
                                + bx + " " + by + " " + bz;
                        try {
                            int result = server.getCommands().getDispatcher().execute(place, source);
                            log("export place result=" + result + " (" + place + ")");
                        } catch (Exception e) {
                            log("export place exception: " + e);
                        }
                        var state = server.overworld().getBlockState(new net.minecraft.core.BlockPos(bx, by + 1, bz));
                        log("export command block state=" + state);
                    });
                }
                if (exportTicks > 12) {
                    exportPhase = 3;
                    exportTicks = 0;
                }
            }
            case 3 -> {
                if (exportTicks == 2) {
                    int bx = (int) Math.floor(exportOrigin[0]);
                    int by = (int) Math.floor(exportOrigin[1]);
                    int bz = (int) Math.floor(exportOrigin[2]);
                    server.execute(() -> {
                        var source = server.createCommandSourceStack().withSuppressedOutput();
                        try {
                            int result = server.getCommands().getDispatcher().execute(
                                    "setblock " + bx + " " + (by + 1) + " " + (bz - 1) + " minecraft:redstone_block", source);
                            log("export power result=" + result);
                        } catch (Exception e) {
                            log("export power exception: " + e);
                        }
                    });
                }
                if (exportTicks > 12) {
                    log("export structure tracked=" + com.particlepanel.panel.Runner.trackedCount());
                    shot(client, "fw_export_2.png");
                    done = true;
                }
            }
            default -> {
            }
        }
    }

    private static double[] exportOrigin;

'''
    idx = s.rfind('}')
    s = s[:idx] + method + s[idx:]
    io.open(p, 'w', encoding='utf-8').write(s)
    print('export test added')
else:
    print('already')
