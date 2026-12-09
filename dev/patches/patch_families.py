# -*- coding: utf-8 -*-
import io

# families
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\FireworkFamily.java'
s = io.open(p, encoding='utf-8').read()
old = '    TEXT("文字", "Text", "文字");'
new = '''    CROSSETTE("十字裂变", "Crossette", "特效"),
    FISH("鱼群", "Fish", "特效"),
    HORSETAIL("马尾", "Horsetail", "球形"),
    DIAMOND("菱形", "Diamond", "图案"),
    TRIANGLE("三角", "Triangle", "图案"),
    NOTE("音符", "Note", "图案"),
    GHOST("幽灵", "Ghost", "特效"),
    PARACHUTE("降落伞", "Parachute", "特效"),
    SERPENT("银蛇", "Serpent", "特效"),
    MINE("地面礼花", "Mine", "地面"),
    MULTI_BREAK("多级爆", "Multi Break", "组合"),
    GLITTER("金粉", "Glitter", "球形"),
    TILT_RING("斜环", "Tilt Ring", "环形"),
    SWARM("群星", "Swarm", "球形"),

    TEXT("文字", "Text", "文字");'''
if old not in s:
    raise SystemExit('family anchor missing')
s = s.replace(old, new)
io.open(p, 'w', encoding='utf-8').write(s)
print('families added')

# preset cases
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\FireworkPreset.java'
s = io.open(p, encoding='utf-8').read()
anchor = '            case TEXT -> {'
cases = '''            case CROSSETTE -> {
                double r = 5.6 * s;
                int life = li(120, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (520 * d), random);
                burst(scene, pts, r, 0.09, 0.12, life, 0, yawDeg, frames, 2.6, 0.78, 0.0006, decay, 0, 0, dust, 1.9);
                for (int i = 0; i < 4; i++) {
                    double ang = Math.PI / 2.0 * i;
                    int before = scene.layers.size();
                    burst(scene, FireworkShapes.sphere((int) (120 * d), random), r * 0.24, 0.2, 0.14,
                            li(55, lf), 4, yawDeg, solidStyle(0xFFFFFF), 1.7, 0.72, 0.0008, 0.998, 0, 0, rod, 1.2);
                    if (scene.layers.size() > before) {
                        Layer mini = scene.layers.get(before);
                        mini.offX = Math.cos(ang) * r * 0.45;
                        mini.offY = Math.sin(ang) * r * 0.45;
                    }
                }
                sparkle(scene, pts, r, 0.09, life, yawDeg, ParticleCatalog.CRIT);
                flash(scene, yawDeg);
            }
            case FISH -> {
                double r = 5.8 * s;
                int life = li(150, lf);
                List<double[]> pts = FireworkShapes.fishSwarm((int) (560 * d), random);
                burst(scene, pts, r, 0.12, 0.16, life, 0, yawDeg, frames, 1.55, 0.86, 0.0012, 0.996, 0.3, 0.2,
                        ParticleCatalog.END_ROD, 1.2);
                sparkle(scene, pts, r, 0.12, life, yawDeg, ParticleCatalog.CRIT);
                flash(scene, yawDeg);
            }
            case HORSETAIL -> {
                double r = 6.0 * s;
                int life = li(185, lf);
                List<double[]> pts = FireworkShapes.horsetail((int) (680 * d));
                burst(scene, pts, r, 0.12, 0.10, life, 0, yawDeg, frames, 2.1, 0.84, 0.0038, 0.996, 0, 0, dust, 1.9);
                embers(scene, pts, r, 0.12, li(240, lf), yawDeg, frames);
                flash(scene, yawDeg);
            }
            case DIAMOND -> {
                double r = 5.8 * s;
                int life = li(135, lf);
                burst(scene, FireworkShapes.diamond((int) (680 * d)), r, 0.05, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.76, 0.0006, 0.997, 0, 0, dust, 1.9);
                flash(scene, yawDeg);
            }
            case TRIANGLE -> {
                double r = 5.8 * s;
                int life = li(135, lf);
                burst(scene, FireworkShapes.triangle((int) (680 * d)), r, 0.05, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.76, 0.0006, 0.997, 0, 0, dust, 1.9);
                flash(scene, yawDeg);
            }
            case NOTE -> {
                double r = 5.6 * s;
                int life = li(140, lf);
                burst(scene, FireworkShapes.note((int) (720 * d)), r, 0.05, 0.05, life, 0, yawDeg, frames,
                        2.6, 0.77, 0.0005, 0.997, 0, 0, dust, 1.9);
                flash(scene, yawDeg);
            }
            case GHOST -> {
                double r = 5.9 * s;
                int life = li(150, lf);
                List<double[]> pts = FireworkShapes.ghost((int) (700 * d), random);
                burst(scene, pts, r, 0.10, 0.10, life, 0, yawDeg, frames, 2.2, 0.80, 0.0005, 0.996, 0.7, 0.15,
                        dust, 1.9);
                sparkle(scene, pts, r, 0.10, life, yawDeg, ParticleCatalog.END_ROD);
                flash(scene, yawDeg);
            }
            case PARACHUTE -> {
                double r = 6.0 * s;
                int life = li(200, lf);
                List<double[]> pts = FireworkShapes.parachute((int) (620 * d));
                burst(scene, pts, r, 0.10, 0.08, life, 0, yawDeg, frames, 1.5, 0.90, 0.0022, 0.997, 0, 0, dust, 1.9);
                embers(scene, pts, r, 0.10, li(230, lf), yawDeg, frames);
                flash(scene, yawDeg);
            }
            case SERPENT -> {
                double r = 5.8 * s;
                int life = li(155, lf);
                List<double[]> pts = FireworkShapes.serpent((int) (650 * d));
                burst(scene, pts, r, 0.10, 0.12, life, 0, yawDeg, frames, 1.2, 0.93, 0.0012, 0.996, 0.9, 0.3,
                        ParticleCatalog.CRIT, 1.1);
                flash(scene, yawDeg);
            }
            case MINE -> {
                double r = 4.8 * s;
                int life = li(80, lf);
                Layer layer = makeLayer(FireworkShapes.mine((int) (700 * d), random), r, 0.20, 0.12,
                        life, 0, frames, ColorMode.GRADIENT, dust, 1.8, yawDeg,
                        FireworkExpr.upward(1.25, 0.60, 0.82, 0.0014, 1.0 / life, 0.997));
                layer.drawTicks = 18;
                scene.layers.add(layer);
            }
            case MULTI_BREAK -> {
                double r = 6.0 * s;
                burst(scene, FireworkShapes.sphere((int) (520 * d), random), r, 0.09, 0.10, li(120, lf), 0, yawDeg,
                        frames, 2.8, 0.75, 0.0008, 0.997, 0, 0, dust, 1.9);
                int before = scene.layers.size();
                burst(scene, FireworkShapes.sphere((int) (360 * d), random), r * 0.62, 0.12, 0.12, li(100, lf), 10, yawDeg,
                        solidStyle(c2), 2.4, 0.78, 0.0008, 0.998, 0, 0, rod, 1.2);
                if (scene.layers.size() > before) {
                    scene.layers.get(before).offY = r * 0.25;
                }
                before = scene.layers.size();
                burst(scene, FireworkShapes.sphere((int) (250 * d), random), r * 0.38, 0.15, 0.15, li(85, lf), 20, yawDeg,
                        solidStyle(0xFFFFFF), 2.2, 0.80, 0.0008, 0.998, 0, 0, rod, 1.1);
                if (scene.layers.size() > before) {
                    scene.layers.get(before).offY = -r * 0.2;
                }
                flash(scene, yawDeg);
            }
            case GLITTER -> {
                double r = 6.2 * s;
                int life = li(170, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (900 * d), random);
                burst(scene, pts, r, 0.09, 0.09, life, 0, yawDeg, frames, 2.8, 0.74, 0.0007, 0.9975, 0.7, 0.15,
                        dust, 1.9);
                sparkle(scene, pts, r, 0.09, life, yawDeg, ParticleCatalog.CRIT);
                flash(scene, yawDeg);
            }
            case TILT_RING -> {
                double r = 6.0 * s;
                int life = li(135, lf);
                burst(scene, FireworkShapes.ring((int) (640 * d), 62, 1.0), r, 0.04, 0.05, life, 0, yawDeg, frames,
                        2.7, 0.76, 0.0007, 0.997, 0, 0, dust, 1.9);
                flash(scene, yawDeg);
            }
            case SWARM -> {
                double r = 5.4 * s;
                int life = li(145, lf);
                List<double[]> pts = FireworkShapes.sphere((int) (780 * d), random);
                burst(scene, pts, r, 0.12, 0.14, life, 0, yawDeg, frames, 2.3, 0.81, 0.0010, 0.996, 1.4, 0.35,
                        dust, 1.9);
                sparkle(scene, pts, r, 0.12, life, yawDeg, ParticleCatalog.CRIT);
                flash(scene, yawDeg);
            }
            case TEXT -> {'''
if anchor not in s:
    raise SystemExit('preset anchor missing')
s = s.replace(anchor, cases)
io.open(p, 'w', encoding='utf-8').write(s)
print('preset cases added')

# registry themes
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\FireworkRegistry.java'
s = io.open(p, encoding='utf-8').read()
anchor = '''        // ---- 文字 ----'''
themes = '''        // ---- 新真实弹种 ----
        theme(FireworkFamily.CROSSETTE, RED_GOLD, BLUE_WHITE, RAINBOW);
        theme(FireworkFamily.FISH, CYAN, GOLD, BLUE_WHITE);
        theme(FireworkFamily.HORSETAIL, GOLD, SILVER, ORANGE);
        theme(FireworkFamily.DIAMOND, WHITE, CYAN, GOLD);
        theme(FireworkFamily.TRIANGLE, RED, GOLD, CYAN);
        theme(FireworkFamily.NOTE, PURPLE_CYAN, GOLD, RAINBOW);
        theme(FireworkFamily.GHOST, WHITE, GREEN_PINK, PURPLE_CYAN);
        theme(FireworkFamily.PARACHUTE, WHITE, SILVER, BLUE_WHITE);
        theme(FireworkFamily.SERPENT, SILVER, GOLD, CYAN);
        theme(FireworkFamily.MINE, ORANGE, GOLD, RED);
        theme(FireworkFamily.MULTI_BREAK, RED_GOLD, BLUE_WHITE, RAINBOW);
        theme(FireworkFamily.GLITTER, GOLD, SILVER, RAINBOW);
        theme(FireworkFamily.TILT_RING, RED_BLUE, GOLD_PURPLE, CYAN_PINK);
        theme(FireworkFamily.SWARM, GOLD, CYAN, PURPLE_CYAN);

        // ---- 文字 ----'''
if anchor not in s:
    raise SystemExit('registry anchor missing')
s = s.replace(anchor, themes)
io.open(p, 'w', encoding='utf-8').write(s)
print('registry themes added')
