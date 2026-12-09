# -*- coding: utf-8 -*-
import io, re

# Shot default size 3
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\Shot.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('public double scale = 1.0;', 'public double scale = 3.0;')
io.open(p, 'w', encoding='utf-8').write(s)

# auto arrange size 3
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\Show.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('shot.scale = 0.85 + random.nextDouble() * 0.35;', 'shot.scale = 3.0;')
io.open(p, 'w', encoding='utf-8').write(s)

# AI generator: all shots size 3
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\ShowGenerator.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('shot.scale = scaleFactor * (0.85 + random.nextDouble() * 0.35);', 'shot.scale = 3.0;')
s = s.replace('shot.scale = 1.0;', 'shot.scale = 3.0;')
s = s.replace('shot.scale = scaleFactor * (1.15 + random.nextDouble() * 0.35);', 'shot.scale = 3.0;')
io.open(p, 'w', encoding='utf-8').write(s)

# addShot default 3
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('shot.scale = 1.0;', 'shot.scale = 3.0;')
io.open(p, 'w', encoding='utf-8').write(s)

# ColorUtil vivid
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\ColorUtil.java'
s = io.open(p, encoding='utf-8').read()
if 'vivid' not in s:
    anchor = '    public static int clampRgb(int value) {'
    method = '''    /** Raises a colour to full brightness and blends a little white, so shells pop. */
    public static int vivid(int rgb, double whiteMix) {
        int r = red(rgb);
        int g = green(rgb);
        int b = blue(rgb);
        int max = Math.max(r, Math.max(g, b));
        if (max <= 0) {
            return rgb(255, 255, 255);
        }
        double gain = 255.0 / max;
        r = (int) Math.min(255, Math.round(r * gain));
        g = (int) Math.min(255, Math.round(g * gain));
        b = (int) Math.min(255, Math.round(b * gain));
        double mix = Math.max(0, Math.min(1, whiteMix));
        r = (int) Math.round(r + (255 - r) * mix);
        g = (int) Math.round(g + (255 - g) * mix);
        b = (int) Math.round(b + (255 - b) * mix);
        return rgb(r, g, b);
    }

'''
    s = s.replace(anchor, method + anchor)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('vivid added')

# FireworkPreset: radii x0.6, brightness, 3D thicken
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\FireworkPreset.java'
s = io.open(p, encoding='utf-8').read()


def radius(m):
    return 'double r = %.2f * s;' % (float(m.group(1)) * 0.6)


s = re.sub(r'double r = ([\d.]+) \* s;', radius, s)

# vivid colors in makeLayer + text
s = s.replace('color = colorAt(mode, this.color1, this.color2, (i + 0.5) / n, random);',
              'color = ColorUtil.vivid(colorAt(mode, this.color1, this.color2, (i + 0.5) / n, random), 0.30);')
s = s.replace('''            if (frameColor >= 0) {
                color = frameColor;
            } else if (mode == ColorMode.RAINBOW) {
                color = ColorUtil.hsv((i + 0.5) / n * 360.0 + random.nextDouble() * 25.0, 0.85, 1.0);
            } else {
                color = colorAt(mode, this.color1, this.color2, (i + 0.5) / n, random);
            }''', '''            if (frameColor >= 0) {
                color = ColorUtil.vivid(frameColor, 0.30);
            } else if (mode == ColorMode.RAINBOW) {
                color = ColorUtil.vivid(ColorUtil.hsv((i + 0.5) / n * 360.0 + random.nextDouble() * 25.0, 0.85, 1.0), 0.25);
            } else {
                color = ColorUtil.vivid(colorAt(mode, this.color1, this.color2, (i + 0.5) / n, random), 0.30);
            }''')
s = s.replace('int color = frames != null && !frames.isEmpty()\n                    ? frames.get(0).rgb\n                    : ColorUtil.hsv(t * 300 + 20, 0.85, 1.0);',
              'int color = ColorUtil.vivid(frames != null && !frames.isEmpty()\n                    ? frames.get(0).rgb\n                    : ColorUtil.hsv(t * 300 + 20, 0.85, 1.0), 0.30);')
# debris brighter colour
s = s.replace('layer.color1 = 0xFF8844;', 'layer.color1 = 0xFFB060;')
s = s.replace('layer.color2 = 0xFF8844;', 'layer.color2 = 0xFFB060;')

# 3D thicken helper and call
if 'thickenFlat' not in s:
    s = s.replace('''            if (main.customSeeds != null && !main.customSeeds.isEmpty()) {''',
                  '''            thickenFlat(scene, main);
            if (main.customSeeds != null && !main.customSeeds.isEmpty()) {''')
    helper = '''    private static boolean isFlatFamily(FireworkFamily family) {
        return switch (family) {
            case HEART, STAR5, STAR6, CROSS, X_CROSS, SMILEY, BUTTERFLY, ROSE, LOTUS, SNOWFLAKE,
                    NOTE, DIAMOND, TRIANGLE, GHOST, PARACHUTE, FISH, SERPENT, TEXT, WAVE, SPIRAL -> true;
            default -> false;
        };
    }

    /** Gives flat 2D patterns real depth by copying the stars in three parallel layers. */
    private void thickenFlat(Scene scene, Layer main) {
        if (!isFlatFamily(this.family) || main.customSeeds == null || main.customSeeds.isEmpty()) {
            return;
        }
        List<Seed> seeds = main.customSeeds;
        List<Seed> sampled = seeds;
        if (seeds.size() > 720) {
            sampled = new ArrayList<>(720);
            int step = Math.max(1, seeds.size() / 720);
            for (int i = 0; i < seeds.size(); i += step) {
                sampled.add(seeds.get(i));
            }
        }
        double depth = Math.max(0.45, main.scale * 0.16);
        List<Seed> out = new ArrayList<>(sampled.size() * 3);
        for (Seed seed : sampled) {
            for (int k = -1; k <= 1; k++) {
                double taper = 1.0 - Math.abs(k) * 0.05;
                out.add(new Seed(seed.x() * taper, seed.y() * taper, seed.z() + k * depth,
                        seed.r(), seed.g(), seed.b(), seed.a()));
            }
        }
        main.customSeeds = out;
        main.count = out.size();
    }

    /** Builds a short rising launch trail that leads to the burst point. */'''
    s = s.replace('    /** Builds a short rising launch trail that leads to the burst point. */', helper)
io.open(p, 'w', encoding='utf-8').write(s)
print('scale/brightness/3d patched')

# Runner caps + smaller launch particles
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\Runner.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('public static final int MAX_TRACKED = 32000;', 'public static final int MAX_TRACKED = 45000;')
s = s.replace('private static final int MAX_PER_TICK = 2200;', 'private static final int MAX_PER_TICK = 2800;')
s = s.replace('private static final int MAX_SPAWN_PER_TICK = 3200;', 'private static final int MAX_SPAWN_PER_TICK = 3600;')
s = s.replace('ParticleCatalog.FLAME.create(rgb, head ? 0.8 : 0.5),', 'ParticleCatalog.FLAME.create(rgb, head ? 0.55 : 0.32),')
s = s.replace('ParticleCatalog.WHITE_SMOKE.create(0xAAAAAA, 1.0),', 'ParticleCatalog.WHITE_SMOKE.create(0xAAAAAA, 0.75),')
io.open(p, 'w', encoding='utf-8').write(s)
print('runner bumped')
