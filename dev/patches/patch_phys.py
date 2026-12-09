# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()

if 'fwphys' not in s:
    s = s.replace('''        if (MODE.equals("fwshow")) {
            fireworkShowTest(client);
            return;
        }''', '''        if (MODE.equals("fwshow")) {
            fireworkShowTest(client);
            return;
        }
        if (MODE.equals("fwphys")) {
            fireworkPhysicsTest(client);
            return;
        }''')

    methods = '''
    private static double[] physOrigin;
    private static int physTicks;
    private static boolean physLogged;

    /** Diagnostic: spawns a bare shell and logs how far its particles travel over time. */
    private static void fireworkPhysicsTest(Minecraft client) {
        switch (phase) {
            case 0 -> {
                if (ticks > 60) {
                    Vec3 eye = client.player.getEyePosition();
                    Vec3 look = client.player.getLookAngle();
                    physOrigin = new double[]{eye.x + look.x * 10.0, eye.y + look.y * 10.0, eye.z + look.z * 10.0};
                    Scene scene = new Scene();
                    Layer layer = new Layer(PresetKind.SPHERE);
                    layer.count = 60;
                    layer.life = 200;
                    layer.particleType = com.particlepanel.panel.ParticleCatalog.END_ROD.ordinal();
                    layer.size = 1.0;
                    layer.customExpr = com.particlepanel.panel.FireworkExpr.shell(3.0, 0.72, 0.0008, 0.005, 0.997);
                    java.util.List<Seed> seeds = new java.util.ArrayList<>();
                    java.util.Random random = new java.util.Random(1);
                    for (int i = 0; i < 60; i++) {
                        double u = random.nextGaussian() * 0.35;
                        double v = random.nextGaussian() * 0.35;
                        double w = random.nextGaussian() * 0.35;
                        seeds.add(new Seed(u, v, w, 1f, 1f, 1f, 1f));
                    }
                    layer.customSeeds = seeds;
                    scene.layers.add(layer);
                    Runner.spawnSceneAt(scene, physOrigin, client);
                    log("phys spawned expr=" + layer.customExpr);
                    phase = 1;
                    ticks = 0;
                    physTicks = 0;
                }
            }
            case 1 -> {
                physTicks++;
                if (physTicks % 5 == 0) {
                    double min = Double.MAX_VALUE;
                    double max = 0;
                    int n = 0;
                    for (net.minecraft.client.particle.Particle particle : Runner.devTracked()) {
                        double dx = ((com.noone.particleex.mixin.IParticleMixin) particle).getX() - physOrigin[0];
                        double dy = ((com.noone.particleex.mixin.IParticleMixin) particle).getY() - physOrigin[1];
                        double dz = ((com.noone.particleex.mixin.IParticleMixin) particle).getZ() - physOrigin[2];
                        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        min = Math.min(min, dist);
                        max = Math.max(max, dist);
                        n++;
                    }
                    log("phys t=" + physTicks + " n=" + n + " min=" + String.format(java.util.Locale.ROOT, "%.2f", min)
                            + " max=" + String.format(java.util.Locale.ROOT, "%.2f", max));
                }
                if (physTicks > 40) {
                    done = true;
                }
            }
            default -> {
            }
        }
    }

'''

    idx = s.rfind('}')
    s = s[:idx] + methods + s[idx:]
    io.open(p, 'w', encoding='utf-8').write(s)
    print('physics test added')
else:
    print('already present')
