// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Procedural show generator used by the "AI 编排" button. It matches a theme, an optional
 * festival, a density/scale and a pattern ratio, then lays out launches, text shells and a finale.
 */
public final class ShowGenerator {
    public enum Theme {
        ROMANTIC("浪漫"), EPIC("震撼"), FESTIVE("喜庆"), DREAMY("梦幻"), TECH("科技"), NATURE("自然");

        public final String zh;

        Theme(String zh) {
            this.zh = zh;
        }
    }

    public static final class Settings {
        public int durationSeconds = 60;
        public int theme = 0;
        public String festivalId;
        public int density = 1;
        public int scale = 1;
        public int patternPercent = 30;
        public boolean finale = true;
    }

    private static final FireworkFamily[][] THEME_FAMILIES = {
            {FireworkFamily.HEART, FireworkFamily.ROSE, FireworkFamily.LOTUS, FireworkFamily.STAR5,
                    FireworkFamily.PEONY, FireworkFamily.BUTTERFLY, FireworkFamily.NOTE},
            {FireworkFamily.CHRYSANTHEMUM, FireworkFamily.PEONY, FireworkFamily.CROWN,
                    FireworkFamily.TRIPLE_BURST, FireworkFamily.MULTI_BREAK, FireworkFamily.GLITTER,
                    FireworkFamily.HORSETAIL, FireworkFamily.CROSSETTE},
            {FireworkFamily.CROSSETTE, FireworkFamily.PEONY, FireworkFamily.DOUBLE_BURST,
                    FireworkFamily.CROWN, FireworkFamily.MINE, FireworkFamily.FOUNTAIN, FireworkFamily.PEACOCK},
            {FireworkFamily.NEBULA, FireworkFamily.GALAXY, FireworkFamily.JELLYFISH,
                    FireworkFamily.PARACHUTE, FireworkFamily.GLITTER, FireworkFamily.SPIRAL, FireworkFamily.FISH},
            {FireworkFamily.CUBE, FireworkFamily.SPIRAL, FireworkFamily.RING, FireworkFamily.TILT_RING,
                    FireworkFamily.SWARM, FireworkFamily.SATURN, FireworkFamily.DIAMOND},
            {FireworkFamily.WILLOW, FireworkFamily.PALM, FireworkFamily.HORSETAIL,
                    FireworkFamily.WATERFALL, FireworkFamily.VOLCANO, FireworkFamily.FISH, FireworkFamily.SERPENT,
                    FireworkFamily.DANDELION}
    };

    private static final String[][] THEME_TEXTS = {
            {"LOVE", "爱你", "心动", "永远"},
            {"WOW", "2026", "震撼", "冲"},
            {"恭喜", "发财", "新年快乐", "福"},
            {"梦", "星河", "幻想", "晚安"},
            {"MC", "未来", "科技", "启动"},
            {"自然", "风", "山川", "星"}
    };

    private ShowGenerator() {
    }

    public static Show generate(Settings settings) {
        Random random = new Random();
        Theme theme = Theme.values()[Math.max(0, Math.min(Theme.values().length - 1, settings.theme))];
        int durationTicks = Math.max(200, Math.min(12000, settings.durationSeconds * 20));
        double densityFactor = switch (Math.max(0, Math.min(2, settings.density))) {
            case 0 -> 1.45;
            case 2 -> 0.68;
            default -> 1.0;
        };
        double scaleFactor = switch (Math.max(0, Math.min(2, settings.scale))) {
            case 0 -> 0.8;
            case 2 -> 1.25;
            default -> 1.0;
        };
        int interval = (int) Math.max(18, 38 * densityFactor);
        Show show = new Show();
        show.name = "AI·" + theme.zh + (settings.festivalId == null ? "" : "·" + festivalName(settings.festivalId));
        show.launchTrails = true;
        show.sounds = true;

        List<FireworkPreset> themePool = poolByFamilies(THEME_FAMILIES[theme.ordinal()]);
        List<FireworkPreset> festivalPool = settings.festivalId == null ? List.of()
                : FireworkRegistry.byFestival(settings.festivalId);
        List<FireworkPreset> patternPool = poolByCategory("图案");
        List<FireworkPreset> groundPool = poolByCategory("地面");
        List<FireworkPreset> textPool = poolByCategory("文字");

        int time = 0;
        int shots = 0;
        int textCount = 0;
        while (time < durationTicks - 30 && shots < 160) {
            FireworkPreset preset;
            if (random.nextInt(100) < settings.patternPercent && !patternPool.isEmpty()) {
                preset = pick(patternPool, random);
            } else if (!festivalPool.isEmpty() && random.nextInt(100) < 55) {
                preset = pick(festivalPool, random);
            } else if (!themePool.isEmpty()) {
                preset = pick(themePool, random);
            } else {
                preset = pick(FireworkRegistry.all(), random);
            }
            Shot shot = new Shot(preset.id, time);
            double[] spot = chooseOffset(show, time, random);
            shot.offX = spot[0];
            shot.offY = spot[1];
            shot.offZ = spot[2];
            shot.spreadX = 1.2 + random.nextDouble() * 3.0;
            shot.spreadY = 0.8 + random.nextDouble() * 2.0;
            shot.spreadZ = 0.6 + random.nextDouble() * 1.6;
            shot.scale = 3.0;
            shot.duration = 70 + random.nextInt(130);
            shot.launch = random.nextInt(100) < 90;
            shot.effects.trail = 1.0 + random.nextDouble() * 0.5;
            shot.effects.debris = 0.9 + random.nextDouble() * 0.6;
            show.shots.add(shot);
            shots++;
            time += Math.max(10, (int) (interval * (0.7 + random.nextDouble() * 0.6)));
        }

        // Text shells at meaningful moments.
        List<FireworkPreset> texts = new ArrayList<>(textPool);
        if (!festivalPool.isEmpty()) {
            for (FireworkPreset preset : festivalPool) {
                if (preset.family == FireworkFamily.TEXT) {
                    texts.add(preset);
                }
            }
        }
        int[] marks = {durationTicks / 4, durationTicks / 2, durationTicks * 3 / 4};
        for (int mark : marks) {
            if (texts.isEmpty() || textCount >= 3) {
                break;
            }
            FireworkPreset preset = pick(texts, random);
            Shot shot = new Shot(preset.id, Math.max(1, mark));
            shot.text = settings.festivalId != null ? festivalText(settings.festivalId)
                    : THEME_TEXTS[theme.ordinal()][random.nextInt(THEME_TEXTS[theme.ordinal()].length)];
            double[] textSpot = chooseOffset(show, Math.max(1, mark), random);
            shot.offX = textSpot[0] * 0.6;
            shot.offY = Math.max(20.0, textSpot[1] + 4.0);
            shot.offZ = textSpot[2] * 0.5;
            shot.scale = 3.0;
            shot.duration = 70 + random.nextInt(130);
            shot.launch = random.nextInt(100) < 90;
            shot.effects.trail = 0.6;
            show.shots.add(shot);
            textCount++;
        }

        // Ground prelude and ground accents.
        if (!groundPool.isEmpty()) {
            Shot start = new Shot(pick(groundPool, random).id, 0);
            start.offX = -8;
            start.offY = 1.0;
            start.scale = 1.0;
            show.shots.add(start);
            Shot end = new Shot(pick(groundPool, random).id, Math.max(30, durationTicks - 60));
            end.offX = 8;
            end.offY = 1.0;
            show.shots.add(end);
        }

        // Finale: a short dense volley of huge shells.
        if (settings.finale) {
            int count = 6 + Math.min(6, settings.density * 3);
            boolean patternFinale = settings.patternPercent >= 50;
            for (int i = 0; i < count; i++) {
                FireworkPreset preset;
                if (patternFinale && !patternPool.isEmpty()) {
                    preset = pick(patternPool, random);
                } else if (!themePool.isEmpty()) {
                    preset = pick(themePool, random);
                } else {
                    preset = pick(FireworkRegistry.all(), random);
                }
                int finaleTime = Math.max(1, durationTicks - 70 + random.nextInt(60));
                Shot shot = new Shot(preset.id, finaleTime);
                double[] finaleSpot = chooseOffset(show, finaleTime, random);
                shot.offX = finaleSpot[0];
                shot.offY = finaleSpot[1];
                shot.spreadX = 4.0;
                shot.spreadY = 3.0;
                shot.scale = 3.0;
                shot.duration = 90 + random.nextInt(110);
                shot.launch = random.nextInt(100) < 90;
                shot.effects.trail = 1.4;
                shot.effects.debris = 1.5;
                shot.effects.smoke = 1.2;
                show.shots.add(shot);
            }
        }

        show.sort();
        show.clampValues();
        return show;
    }

    private static List<FireworkPreset> poolByFamilies(FireworkFamily[] families) {
        List<FireworkPreset> out = new ArrayList<>();
        for (FireworkPreset preset : FireworkRegistry.all()) {
            if (preset.family == FireworkFamily.TEXT) {
                continue;
            }
            for (FireworkFamily family : families) {
                if (preset.family == family) {
                    out.add(preset);
                    break;
                }
            }
        }
        return out;
    }

    private static List<FireworkPreset> poolByCategory(String category) {
        List<FireworkPreset> out = new ArrayList<>();
        for (FireworkPreset preset : FireworkRegistry.all()) {
            if (preset.family.category.equals(category)) {
                out.add(preset);
            }
        }
        return out;
    }

    /** Picks a spot that is far from other shots within a 8 second window, so shells do not overlap. */
    private static double[] chooseOffset(Show show, int time, Random random) {
        double bestX = 0;
        double bestY = 20;
        double bestZ = 0;
        double bestDistance = -1;
        for (int attempt = 0; attempt < 18; attempt++) {
            double x = (random.nextDouble() * 2.0 - 1.0) * 38.0;
            double y = 12.0 + random.nextDouble() * 26.0;
            double z = (random.nextDouble() * 2.0 - 1.0) * 18.0;
            double nearest = 1.0E9;
            for (Shot shot : show.shots) {
                if (Math.abs(shot.time - time) >= 160) {
                    continue;
                }
                double dx = x - shot.offX;
                double dy = (y - shot.offY) * 1.2;
                double dz = z - shot.offZ;
                nearest = Math.min(nearest, Math.sqrt(dx * dx + dy * dy + dz * dz));
            }
            if (nearest > bestDistance) {
                bestDistance = nearest;
                bestX = x;
                bestY = y;
                bestZ = z;
            }
            if (nearest > 30.0) {
                break;
            }
        }
        return new double[]{bestX, bestY, bestZ};
    }

    private static FireworkPreset pick(List<FireworkPreset> pool, Random random) {
        return pool.get(random.nextInt(pool.size()));
    }

    private static String festivalName(String id) {
        Festival festival = Festival.byId(id);
        return festival == null ? "" : festival.zh();
    }

    private static String festivalText(String id) {
        Festival festival = Festival.byId(id);
        return festival == null ? "节日" : festival.text();
    }
}
