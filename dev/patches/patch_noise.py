# -*- coding: utf-8 -*-
import io

# ---- twinkle floor + brighter main colour decay ----
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\FireworkExpr.java'
s = io.open(p, encoding='utf-8').read()
old = '''        if (twinkleFreq > 0.0001) {
            double base = Math.max(0.0, Math.min(0.95, twinkleBase));
            sb.append("alpha=(").append(fmt(base)).append("+").append(fmt(1.0 - base))
                    .append("*abs(sin(t*").append(fmt(twinkleFreq)).append(")))*max(0,1-t*")
                    .append(fmt(fade)).append(");");
        } else {'''
new = '''        if (twinkleFreq > 0.0001) {
            double base = Math.max(0.0, Math.min(0.95, twinkleBase));
            // Keep a 55% floor so twinkle never looks like broken on/off flicker.
            sb.append("alpha=(0.55+0.45*(").append(fmt(base)).append("+").append(fmt(1.0 - base))
                    .append("*abs(sin(t*").append(fmt(twinkleFreq)).append("))))*max(0,1-t*")
                    .append(fmt(fade)).append(");");
        } else {'''
if old not in s:
    raise SystemExit('twinkle block missing')
s = s.replace(old, new)
old2 = '''    private static void appendColorDecay(StringBuilder sb, double colorDecay) {
        if (colorDecay < 0.99999) {
            sb.append("cr=cr*").append(fmt(colorDecay)).append(";");
            sb.append("cg=cg*").append(fmt(colorDecay)).append(";");
            sb.append("cb=cb*").append(fmt(colorDecay)).append(";");
        }
    }'''
new2 = '''    private static void appendColorDecay(StringBuilder sb, double colorDecay) {
        double decay = colorDecay;
        // Main stars barely dim (they must stay visibly bright); only debris/embers get darker.
        if (decay >= 0.996 && decay < 0.9995) {
            decay = 0.9995;
        }
        if (decay < 0.99999) {
            sb.append("cr=cr*").append(fmt(decay)).append(";");
            sb.append("cg=cg*").append(fmt(decay)).append(";");
            sb.append("cb=cb*").append(fmt(decay)).append(";");
        }
    }'''
if old2 not in s:
    raise SystemExit('decay block missing')
s = s.replace(old2, new2)
io.open(p, 'w', encoding='utf-8').write(s)
print('expr patched')

# ---- preset: remove triple thickening, add curl + noise jitter, brighter vivid ----
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\FireworkPreset.java'
s = io.open(p, encoding='utf-8').read()

s = s.replace('''    private EffectParams fx = new EffectParams();''', '''    private EffectParams fx = new EffectParams();
    private long noiseSeed;''')
s = s.replace('''        this.fx = effects == null ? new EffectParams() : effects;
        Random random = new Random();''', '''        this.fx = effects == null ? new EffectParams() : effects;
        Random random = new Random();
        this.noiseSeed = random.nextLong() & 0xFFFFFFFFFFL;''')

# remove thickenFlat call
s = s.replace('''            thickenFlat(scene, main);
            if (main.customSeeds != null && !main.customSeeds.isEmpty()) {''', '''            if (main.customSeeds != null && !main.customSeeds.isEmpty()) {''')

# curl in makeLayer
old3 = '''        for (int i = 0; i < n && i < points.size(); i++) {
            double[] p = points.get(i);
            double jitter = 1.0 + (random.nextDouble() * 2.0 - 1.0) * thickness;
            double u = p[0] * seed * jitter;
            double v = p[1] * seed * jitter;
            double w = p[2] * seed * jitter;'''
new3 = '''        boolean flat = isFlatFamily(this.family);
        for (int i = 0; i < n && i < points.size(); i++) {
            double[] p = points.get(i);
            double n1 = Noise.fbm(i * 0.17 + 0.3, 1.7 + this.noiseSeed * 0.00001, 4.2);
            double n2 = Noise.fbm(i * 0.11 + 5.1, 3.3, 8.4 + this.noiseSeed * 0.00001);
            double n3 = Noise.fbm(i * 0.23 + 9.7, 6.9, 2.2);
            // Per-axis variation: every star gets a slightly different direction, so the
            // shell scatters sideways instead of looking like a perfect radial copy.
            double u = p[0] * seed * (1.0 + (n1 * 2.0 - 1.0) * thickness * 2.4);
            double v = p[1] * seed * (1.0 + (n2 * 2.0 - 1.0) * thickness * 2.4);
            double w = p[2] * seed * (1.0 + (n3 * 2.0 - 1.0) * thickness * 2.4);
            if (flat && w == 0.0) {
                // Gentle cylindrical bend: depth without the "thick slab" look.
                w = u * 0.16;
            }'''
if old3 not in s:
    raise SystemExit('makeLayer loop missing')
s = s.replace(old3, new3)

# colour noise jitter after color selection
old4 = '''            seeds.add(new Seed(x, v, z,
                    ColorUtil.red(color) / 255f,
                    ColorUtil.green(color) / 255f,
                    ColorUtil.blue(color) / 255f,
                    1.0f));'''
new4 = '''            double tint = 0.9 + n2 * 0.2;
            int rr = (int) Math.min(255, ColorUtil.red(color) * tint);
            int gg = (int) Math.min(255, ColorUtil.green(color) * tint);
            int bb = (int) Math.min(255, ColorUtil.blue(color) * tint);
            seeds.add(new Seed(x, v, z, rr / 255f, gg / 255f, bb / 255f, 1.0f));'''
if old4 not in s:
    raise SystemExit('seed creation missing')
s = s.replace(old4, new4)

# stronger vivid
s = s.replace('ColorUtil.vivid(colorAt(mode, this.color1, this.color2, (i + 0.5) / n, random), 0.30)',
              'ColorUtil.vivid(colorAt(mode, this.color1, this.color2, (i + 0.5) / n, random), 0.38)')
s = s.replace('ColorUtil.vivid(colorAt(mode, this.color1, this.color2, (i + 0.5) / n, random), 0.30)',
              'ColorUtil.vivid(colorAt(mode, this.color1, this.color2, (i + 0.5) / n, random), 0.38)')

# text layer: noise jitter and per-point tint
old5 = '''        for (double[] p : points) {
            double u = p[0] * seed;
            double v = p[1] * seed;
            double x = -u * Math.cos(yaw);
            double z = -u * Math.sin(yaw);
            double t = (p[0] - minU) / span;
            int color = ColorUtil.vivid(frames != null && !frames.isEmpty()
                    ? frames.get(0).rgb
                    : ColorUtil.hsv(t * 300 + 20, 0.85, 1.0), 0.30);
            seeds.add(new Seed(x, v, z,
                    ColorUtil.red(color) / 255f, ColorUtil.green(color) / 255f, ColorUtil.blue(color) / 255f, 1f));
        }'''
new5 = '''        int index = 0;
        for (double[] p : points) {
            double n1 = Noise.fbm(index * 0.21, 2.2, 7.7 + this.noiseSeed * 0.00001);
            double n2 = Noise.fbm(index * 0.13 + 3.1, 9.4, 1.5);
            double u = (p[0] + (n1 - 0.5) * 0.10) * seed;
            double v = (p[1] + (n2 - 0.5) * 0.10) * seed;
            double depth = (n2 - 0.5) * seed * 0.35;
            double x = -u * Math.cos(yaw) - depth * Math.sin(yaw);
            double z = -u * Math.sin(yaw) + depth * Math.cos(yaw);
            double t = (p[0] - minU) / span;
            int color = ColorUtil.vivid(frames != null && !frames.isEmpty()
                    ? frames.get(0).rgb
                    : ColorUtil.hsv(t * 300 + 20, 0.85, 1.0), 0.38);
            double tint = 0.88 + n1 * 0.24;
            seeds.add(new Seed(x, v, z,
                    (float) Math.min(1, ColorUtil.red(color) / 255f * tint),
                    (float) Math.min(1, ColorUtil.green(color) / 255f * tint),
                    (float) Math.min(1, ColorUtil.blue(color) / 255f * tint), 1f));
            index++;
            if (n2 < 0.06) {
                // Drop a few points so the text/grid is less regular.
                seeds.remove(seeds.size() - 1);
            }
        }'''
if old5 not in s:
    raise SystemExit('text loop missing')
s = s.replace(old5, new5)

io.open(p, 'w', encoding='utf-8').write(s)
print('preset noise/brightness patched')

# ---- AI durations + addShot jitter ----
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\ShowGenerator.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('''            shot.scale = 3.0;
            shot.effects.trail''', '''            shot.scale = 3.0;
            shot.duration = 70 + random.nextInt(130);
            shot.launch = random.nextInt(100) < 90;
            shot.effects.trail''')
s = s.replace('''            shot.scale = 3.0;
            shot.effects.trail = 0.6;''', '''            shot.scale = 3.0;
            shot.duration = 130 + random.nextInt(70);
            shot.launch = random.nextInt(100) < 85;
            shot.effects.trail = 0.6;''')
s = s.replace('''                shot.scale = 3.0;
                shot.effects.trail = 1.4;''', '''                shot.scale = 3.0;
                shot.duration = 90 + random.nextInt(110);
                shot.launch = random.nextInt(100) < 90;
                shot.effects.trail = 1.4;''')
io.open(p, 'w', encoding='utf-8').write(s)
print('AI durations patched')

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('''        shot.offX = (RANDOM.nextDouble() * 2.0 - 1.0) * 5.0;
        shot.offY = 3.0 + RANDOM.nextDouble() * 5.0;
        shot.offZ = (RANDOM.nextDouble() * 2.0 - 1.0) * 1.5;''', '''        shot.offX = (RANDOM.nextDouble() * 2.0 - 1.0) * 8.0;
        shot.offY = 5.0 + RANDOM.nextDouble() * 11.0;
        shot.offZ = (RANDOM.nextDouble() * 2.0 - 1.0) * 3.0;
        shot.duration = 80 + RANDOM.nextInt(120);''')
io.open(p, 'w', encoding='utf-8').write(s)
print('addShot jitter/duration patched')
