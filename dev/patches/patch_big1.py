# -*- coding: utf-8 -*-
import io, re

# ---------------- Runner: caps + direct trail puff ----------------
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\Runner.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('public static final int MAX_TRACKED = 20000;', 'public static final int MAX_TRACKED = 32000;')
s = s.replace('private static final int MAX_PER_TICK = 1500;', 'private static final int MAX_PER_TICK = 2200;')
s = s.replace('private static final int MAX_SPAWN_PER_TICK = 2000;', 'private static final int MAX_SPAWN_PER_TICK = 3200;')

if 'spawnTrailPuff' not in s:
    anchor = '''    /** Removes every particle spawned by this mod. */
    public static void clearAll() {'''
    method = '''    /**
     * Spawns one small rocket-trail puff directly, without creating a scene run.
     * Used by the ascending rockets so a 26 tick ascent cannot exhaust the run limit.
     */
    public static void spawnTrailPuff(Minecraft client, double x, double y, double z, boolean head) {
        if (client == null || client.level == null) {
            return;
        }
        int budget = MAX_TRACKED - TRACKED.size();
        if (budget <= 0) {
            return;
        }
        int flames = head ? 3 : 4;
        for (int i = 0; i < flames && budget > 0; i++) {
            double ox = (RANDOM.nextDouble() - 0.5) * 0.22;
            double oy = (RANDOM.nextDouble() - 0.5) * 0.22;
            double oz = (RANDOM.nextDouble() - 0.5) * 0.22;
            int rgb = 0xFFB347;
            try {
                Particle particle = ParticleUtil.spawnParticle(
                        ParticleCatalog.FLAME.create(rgb, head ? 0.9 : 0.65),
                        x + ox, y + oy, z + oz, x, y, z,
                        1.0f, 0.70f, 0.22f, 1.0f,
                        0.0, 0.0, 0.0,
                        14,
                        "vx=x*0.05;vy=-0.035;vz=z*0.05;alpha=max(0,1-t*0.075)",
                        1.0, null);
                if (particle != null) {
                    TRACKED.add(particle);
                    budget--;
                }
            } catch (RuntimeException ignored) {
                // Trail particles are cosmetic; never fail the rocket.
            }
        }
        if (budget > 0) {
            try {
                Particle smoke = ParticleUtil.spawnParticle(
                        ParticleCatalog.WHITE_SMOKE.create(0xAAAAAA, 1.0),
                        x, y, z, x, y, z,
                        0.65f, 0.65f, 0.65f, 0.7f,
                        0.0, 0.0, 0.0,
                        20,
                        "vx=x*0.02;vy=0.01;vz=z*0.02;alpha=max(0,1-t*0.045)",
                        1.0, null);
                if (smoke != null) {
                    TRACKED.add(smoke);
                }
            } catch (RuntimeException ignored) {
                // Cosmetic only.
            }
        }
    }

'''
    if anchor not in s:
        raise SystemExit('Runner clearAll anchor missing')
    s = s.replace(anchor, method + anchor)
io.open(p, 'w', encoding='utf-8').write(s)
print('runner patched')

# ---------------- ShowRunner: long accelerating ascent ----------------
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\ShowRunner.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('private static final int TRAIL_TICKS = 9;', 'private static final int TRAIL_TICKS = 26;')

old_tick = '''            if (age >= rocket.start && age <= rocket.end) {
                int dur = Math.max(1, rocket.end - rocket.start);
                double t0 = Math.max(0.0, (age - 1 - rocket.start) / (double) dur);
                double t1 = Math.max(0.0, (age - rocket.start) / (double) dur);
                for (int sub = 1; sub <= 3; sub++) {
                    double t = t0 + (t1 - t0) * sub / 3.0;
                    double eased = t * t;
                    double y = rocket.fromY + (rocket.to[1] - rocket.fromY) * eased;
                    Runner.spawnSceneAt(rocket.puff, new double[]{rocket.to[0], y, rocket.to[2]}, client);
                }
            }'''
new_tick = '''            if (age >= rocket.start && age <= rocket.end) {
                int dur = Math.max(1, rocket.end - rocket.start);
                double t0 = Math.max(0.0, (age - 1 - rocket.start) / (double) dur);
                double t1 = Math.max(0.0, (age - rocket.start) / (double) dur);
                for (int sub = 1; sub <= 4; sub++) {
                    double t = t0 + (t1 - t0) * sub / 4.0;
                    double eased = t * t * t;
                    double y = rocket.fromY + (rocket.to[1] - rocket.fromY) * eased;
                    Runner.spawnTrailPuff(client, rocket.to[0], y, rocket.to[2], sub == 4);
                }
            }'''
if old_tick not in s:
    raise SystemExit('rocket tick block missing')
s = s.replace(old_tick, new_tick)

s = s.replace('ROCKETS.add(new Rocket(age, age + TRAIL_TICKS, pos[1] - 8.5, pos, buildRocketPuff()));',
              'ROCKETS.add(new Rocket(age, age + TRAIL_TICKS, groundBelow(client, pos), pos));')

# replace buildRocketPuff with groundBelow
start = s.find('    /** A tiny spark/smoke puff used for the ascending rocket trail. */')
end = s.find('    private static void playBlast(Minecraft client, double[] pos) {')
if start < 0 or end < 0:
    raise SystemExit('buildRocketPuff block missing')
ground = '''    /** Finds the ground under the burst point so the rocket really launches from the surface. */
    private static double groundBelow(Minecraft client, double[] pos) {
        if (client == null || client.level == null) {
            return pos[1] - 25.0;
        }
        Vec3 from = new Vec3(pos[0], pos[1], pos[2]);
        Vec3 to = from.add(0.0, -80.0, 0.0);
        net.minecraft.world.level.ClipContext context = new net.minecraft.world.level.ClipContext(
                from, to,
                net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                client.player);
        net.minecraft.world.phys.BlockHitResult hit = client.level.clip(context);
        if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            return hit.getLocation().y;
        }
        return pos[1] - 25.0;
    }

'''
s = s[:start] + ground + s[end:]

s = s.replace('''    private record Rocket(int start, int end, double fromY, double[] to, Scene puff) {
    }''', '''    private record Rocket(int start, int end, double fromY, double[] to) {
    }''')

# raise the "player front" origin
s = s.replace('return frontOfPlayer(client, 30.0);', 'return frontOfPlayer(client, 45.0);')
io.open(p, 'w', encoding='utf-8').write(s)
print('show runner patched')

# ---------------- FireworkPreset: bigger shells + realism layers ----------------
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\FireworkPreset.java'
s = io.open(p, encoding='utf-8').read()

# radii x1.35
def radius(m):
    v = float(m.group(1)) * 1.35
    return 'double r = %.2f * s;' % v
s = re.sub(r'double r = ([\d.]+) \* s;', radius, s)

# counts x1.25
def count(m):
    v = int(int(m.group(1)) * 1.25)
    return '(int) (%d * d)' % v
s = re.sub(r'\(int\) \((\d+) \* d\)', count, s)

# larger particles again
s = s.replace('dust, 1.95', 'dust, 2.25').replace('dust, 2.0', 'dust, 2.3').replace('dust, 1.9', 'dust, 2.2').replace('dust, 2.1', 'dust, 2.35')
s = s.replace('rod, 1.5', 'rod, 1.75').replace('rod, 1.4', 'rod, 1.65').replace('rod, 1.3', 'rod, 1.55')

# call the realism layers after the switch
old_ret = '''        }
        return scene;
    }

    /** Builds a short rising launch trail that leads to the burst point. */'''
new_ret = '''        }

        if (!scene.layers.isEmpty() && hasRealismLayers(this.family)) {
            Layer main = scene.layers.get(0);
            shockwave(scene, main.scale, yawDeg);
            smoke(scene, main.scale, yawDeg);
            if (main.customSeeds != null && !main.customSeeds.isEmpty()) {
                debris(scene, main.customSeeds, main.scale, main.life, yawDeg);
            }
        }
        return scene;
    }

    private static boolean hasRealismLayers(FireworkFamily family) {
        return switch (family) {
            case FOUNTAIN, VOLCANO, WATERFALL, COMET, METEOR, ROCKET -> false;
            default -> true;
        };
    }

    /** Short expanding blast wave: a flat, fast ring that fades in a few ticks. */
    private void shockwave(Scene scene, double radius, double yawDeg) {
        int count = 90;
        List<double[]> pts = new ArrayList<>(count);
        Random random = new Random();
        for (int i = 0; i < count; i++) {
            double a = (i + random.nextDouble() * 0.35) / count * Math.PI * 2.0;
            double rr = 0.85 + random.nextDouble() * 0.3;
            pts.add(new double[]{Math.cos(a) * rr, (random.nextDouble() - 0.5) * 0.06, Math.sin(a) * rr});
        }
        double seed = Math.max(0.35, radius * 0.07);
        Layer layer = makeLayer(pts, seed, 1.0, 0.05, 12, 0, null, ColorMode.SOLID,
                ParticleCatalog.GLOW, 2.6, yawDeg,
                "vx=4.6*dx*pow(0.58,t);vy=4.6*dy*pow(0.58,t);vz=4.6*dz*pow(0.58,t);alpha=max(0,1-t*0.085)");
        layer.color1 = 0xFFFFF2;
        layer.color2 = 0xFFFFF2;
        scene.layers.add(layer);
    }

    /** Slow, long-lived smoke cloud left where the shell detonated. */
    private void smoke(Scene scene, double radius, double yawDeg) {
        int count = 55;
        List<double[]> pts = new ArrayList<>(count);
        Random random = new Random();
        for (int i = 0; i < count; i++) {
            double a = random.nextDouble() * Math.PI * 2.0;
            double b = random.nextDouble() * 2.0 - 1.0;
            double ring = Math.sqrt(Math.max(0.0, 1.0 - b * b));
            double rr = Math.cbrt(random.nextDouble()) * 0.9;
            pts.add(new double[]{Math.cos(a) * ring * rr, b * rr, Math.sin(a) * ring * rr});
        }
        Layer layer = makeLayer(pts, Math.max(0.8, radius * 0.22), 1.0, 0.15, 90, 0, null, ColorMode.SOLID,
                ParticleCatalog.WHITE_SMOKE, 3.4, yawDeg,
                "vx=x*0.012;vy=0.010;vz=z*0.012;alpha=max(0,1-t*0.011)");
        layer.color1 = 0x9A9A9A;
        layer.color2 = 0x9A9A9A;
        scene.layers.add(layer);
    }

    /** Burning fragments that keep falling long after the stars have faded. */
    private void debris(Scene scene, List<Seed> seeds, double radius, int life, double yawDeg) {
        List<Seed> sample = new ArrayList<>();
        int step = Math.max(6, seeds.size() / 260);
        for (int i = 0; i < seeds.size(); i += step) {
            sample.add(seeds.get(i));
        }
        if (sample.isEmpty()) {
            return;
        }
        int debrisLife = (int) Math.min(400, Math.max(60, life * 2.1));
        String expr = FireworkExpr.shell(0.85, 0.94, 0.0028, 1.0 / debrisLife, 0.995, 0.35, 0.25)
                + "vx=vx+0.0007*t;vz=vz+0.0004*t;";
        Layer layer = new Layer(PresetKind.SPHERE);
        layer.colorMode = ColorMode.SOLID;
        layer.color1 = 0xFF8844;
        layer.color2 = 0xFF8844;
        layer.count = sample.size();
        layer.scale = radius;
        layer.life = debrisLife;
        layer.particleType = ParticleCatalog.FLAME.ordinal();
        layer.size = 1.0;
        layer.customExpr = expr;
        layer.customSeeds = sample;
        scene.layers.add(layer);
    }

    /** Builds a short rising launch trail that leads to the burst point. */'''
if old_ret not in s:
    raise SystemExit('preset return anchor missing')
s = s.replace(old_ret, new_ret)

io.open(p, 'w', encoding='utf-8').write(s)
print('preset patched')

# ---------------- origin / sample distances ----------------
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('show.manualX = eye.x + look.x * 30.0;', 'show.manualX = eye.x + look.x * 45.0;')
s = s.replace('show.manualY = eye.y + look.y * 30.0 + 4.0;', 'show.manualY = eye.y + look.y * 45.0 + 18.0;')
s = s.replace('show.manualZ = eye.z + look.z * 30.0;', 'show.manualZ = eye.z + look.z * 45.0;')
s = s.replace('this.show.manualX = eye.x + look.x * 30.0;', 'this.show.manualX = eye.x + look.x * 45.0;')
s = s.replace('this.show.manualY = eye.y + look.y * 30.0 + 4.0;', 'this.show.manualY = eye.y + look.y * 45.0 + 18.0;')
s = s.replace('this.show.manualZ = eye.z + look.z * 30.0;', 'this.show.manualZ = eye.z + look.z * 45.0;')
io.open(p, 'w', encoding='utf-8').write(s)

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\ShowRunner.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('return frontOfPlayer(client, 45.0);', 'return frontOfPlayer(client, 45.0, 18.0);')
s = s.replace('''    public static double[] frontOfPlayer(Minecraft client, double distance) {''',
              '''    public static double[] frontOfPlayer(Minecraft client, double distance) {
        return frontOfPlayer(client, distance, 4.0);
    }

    public static double[] frontOfPlayer(Minecraft client, double distance, double lift) {''')
# inside the method, change the +4.0 lift
s = s.replace('return new double[]{eye.x + look.x * distance, eye.y + look.y * distance + 4.0, eye.z + look.z * distance};',
              'return new double[]{eye.x + look.x * distance, eye.y + look.y * distance + lift, eye.z + look.z * distance};')
io.open(p, 'w', encoding='utf-8').write(s)
print('origin patched')
