# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\ShowRunner.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:200])
    s = s.replace(old, new)


rep('''    private static final int TRAIL_TICKS = 9;
    private static final Random RANDOM = new Random();''',
    '''    private static final int TRAIL_TICKS = 9;
    private static final Random RANDOM = new Random();
    private static final List<Rocket> ROCKETS = new ArrayList<>();''')

rep('''        fired = new boolean[copy.shots.size()];
        PENDING.clear();
    }''',
    '''        fired = new boolean[copy.shots.size()];
        PENDING.clear();
        ROCKETS.clear();
    }''')

rep('''    public static void stop() {
        playing = false;
        PENDING.clear();
    }''',
    '''    public static void stop() {
        playing = false;
        PENDING.clear();
        ROCKETS.clear();
    }''')

# process rockets at the start of tick
rep('''        for (Iterator<Pending> iterator = PENDING.iterator(); iterator.hasNext(); ) {''',
    '''        for (Iterator<Rocket> rockets = ROCKETS.iterator(); rockets.hasNext(); ) {
            Rocket rocket = rockets.next();
            if (age >= rocket.start && age <= rocket.end) {
                double t = (age - rocket.start) / (double) Math.max(1, rocket.end - rocket.start);
                double eased = t * t;
                double y = rocket.fromY + (rocket.to[1] - rocket.fromY) * eased;
                Runner.spawnSceneAt(rocket.puff, new double[]{rocket.to[0], y, rocket.to[2]}, client);
            }
            if (age > rocket.end) {
                rockets.remove();
            }
        }
        for (Iterator<Pending> iterator = PENDING.iterator(); iterator.hasNext(); ) {''')

# fire(): replace the static trail spawn with a rocket
rep('''        if (launch) {
            Scene trail = preset.buildLaunchTrail(shot.scale, 0xFFD27A, yaw);
            Runner.spawnSceneAt(trail, pos, client);
            if (sound) {
                playLaunch(client, pos);
            }
            PENDING.add(new Pending(age + TRAIL_TICKS, scene, pos, sound));
        } else {''',
    '''        if (launch) {
            ROCKETS.add(new Rocket(age, age + TRAIL_TICKS, pos[1] - 8.5, pos, buildRocketPuff()));
            if (sound) {
                playLaunch(client, pos);
            }
            PENDING.add(new Pending(age + TRAIL_TICKS, scene, pos, sound));
        } else {''')

# add puff builder + record before playBlast
rep('''    private static void playBlast(Minecraft client, double[] pos) {''',
    '''    /** A tiny spark/smoke puff used for the ascending rocket trail. */
    private static Scene buildRocketPuff() {
        Scene scene = new Scene();
        Random random = new Random();
        List<Seed> sparks = new ArrayList<>(8);
        List<Seed> smoke = new ArrayList<>(5);
        for (int i = 0; i < 8; i++) {
            sparks.add(new Seed((random.nextDouble() - 0.5) * 0.12, (random.nextDouble() - 0.5) * 0.12,
                    (random.nextDouble() - 0.5) * 0.12, 1f, 0.78f, 0.35f, 1f));
        }
        for (int i = 0; i < 5; i++) {
            smoke.add(new Seed((random.nextDouble() - 0.5) * 0.20, (random.nextDouble() - 0.5) * 0.20,
                    (random.nextDouble() - 0.5) * 0.20, 0.55f, 0.55f, 0.55f, 0.7f));
        }
        Layer spark = new Layer(PresetKind.SPHERE);
        spark.colorMode = ColorMode.SOLID;
        spark.color1 = 0xFFC864;
        spark.color2 = 0xFFC864;
        spark.count = sparks.size();
        spark.scale = 1.0;
        spark.life = 14;
        spark.particleType = ParticleCatalog.FLAME.ordinal();
        spark.size = 0.9;
        spark.customExpr = "vx=x*0.05;vy=-0.03;vz=z*0.05;alpha=max(0,1-t*0.07)";
        spark.customSeeds = sparks;
        Layer fume = new Layer(PresetKind.SPHERE);
        fume.colorMode = ColorMode.SOLID;
        fume.color1 = 0xAAAAAA;
        fume.color2 = 0xAAAAAA;
        fume.count = smoke.size();
        fume.scale = 1.0;
        fume.life = 18;
        fume.particleType = ParticleCatalog.WHITE_SMOKE.ordinal();
        fume.size = 1.1;
        fume.customExpr = "vx=x*0.03;vy=-0.01;vz=z*0.03;alpha=max(0,1-t*0.05)";
        fume.customSeeds = smoke;
        scene.layers.add(spark);
        scene.layers.add(fume);
        return scene;
    }

    private static void playBlast(Minecraft client, double[] pos) {''')

rep('''    private record Pending(int due, Scene scene, double[] origin, boolean sound) {
    }''',
    '''    private record Pending(int due, Scene scene, double[] origin, boolean sound) {
    }

    private record Rocket(int start, int end, double fromY, double[] to, Scene puff) {
    }''')

io.open(p, 'w', encoding='utf-8').write(s)
print('rocket ascent implemented')

# widen default spreads for random shows
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\Show.java'
s = io.open(p, encoding='utf-8').read()
if 'shot.spreadX' not in s:
    s = s.replace('''            shot.scale = 0.85 + random.nextDouble() * 0.35;''',
                  '''            shot.scale = 0.85 + random.nextDouble() * 0.35;
            shot.spreadX = 1.5 + random.nextDouble() * 2.5;
            shot.spreadY = 0.8 + random.nextDouble() * 1.8;
            shot.spreadZ = 0.8 + random.nextDouble() * 1.5;''')
    io.open(p, 'w', encoding='utf-8').write(s)
    print('auto spread added')
