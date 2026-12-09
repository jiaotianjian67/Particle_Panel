// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.function.BiFunction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/**
 * Curated list of particle options that look good for preset shapes.
 * Each entry knows how to build a {@link ParticleOptions} from a base RGB color and a size.
 */
public enum ParticleCatalog {
    DUST("dust", "彩色尘埃", "Dust", (rgb, size) -> new DustParticleOptions(rgb & 0xFFFFFF, (float) Math.max(0.1, size))),
    END_ROD("end_rod", "末地烛光", "End Rod", (rgb, size) -> ParticleTypes.END_ROD),
    FLAME("flame", "火焰", "Flame", (rgb, size) -> ParticleTypes.FLAME),
    SOUL_FIRE_FLAME("soul_fire_flame", "灵魂火", "Soul Fire Flame", (rgb, size) -> ParticleTypes.SOUL_FIRE_FLAME),
    GLOW("glow", "荧光", "Glow", (rgb, size) -> ParticleTypes.GLOW),
    CRIT("crit", "暴击星", "Crit", (rgb, size) -> ParticleTypes.CRIT),
    ENCHANTED_HIT("enchanted_hit", "附魔暴击", "Enchanted Hit", (rgb, size) -> ParticleTypes.ENCHANTED_HIT),
    ENCHANT("enchant", "附魔符文", "Enchant", (rgb, size) -> ParticleTypes.ENCHANT),
    HAPPY_VILLAGER("happy_villager", "快乐村民", "Happy Villager", (rgb, size) -> ParticleTypes.HAPPY_VILLAGER),
    SNOWFLAKE("snowflake", "雪花", "Snowflake", (rgb, size) -> ParticleTypes.SNOWFLAKE),
    TOTEM("totem_of_undying", "不死图腾", "Totem", (rgb, size) -> ParticleTypes.TOTEM_OF_UNDYING),
    ELECTRIC_SPARK("electric_spark", "电火花", "Electric Spark", (rgb, size) -> ParticleTypes.ELECTRIC_SPARK),
    WAX_ON("wax_on", "涂蜡", "Wax On", (rgb, size) -> ParticleTypes.WAX_ON),
    CHERRY_LEAVES("cherry_leaves", "樱花", "Cherry Leaves", (rgb, size) -> ParticleTypes.CHERRY_LEAVES),
    HEART("heart", "爱心", "Heart", (rgb, size) -> ParticleTypes.HEART),
    NOTE("note", "音符", "Note", (rgb, size) -> ParticleTypes.NOTE),
    PORTAL("portal", "传送门", "Portal", (rgb, size) -> ParticleTypes.PORTAL),
    FIREWORK("firework", "烟花火花", "Firework", (rgb, size) -> ParticleTypes.FIREWORK),
    WHITE_SMOKE("white_smoke", "白烟", "White Smoke", (rgb, size) -> ParticleTypes.WHITE_SMOKE),
    SMALL_GUST("small_gust", "微风", "Small Gust", (rgb, size) -> ParticleTypes.SMALL_GUST),
    SPORE("spore_blossom_air", "孢子", "Spore", (rgb, size) -> ParticleTypes.SPORE_BLOSSOM_AIR),
    MYCELIUM("mycelium", "菌丝", "Mycelium", (rgb, size) -> ParticleTypes.MYCELIUM);

    public final String id;
    public final String zh;
    public final String en;
    private final BiFunction<Integer, Double, ParticleOptions> factory;

    ParticleCatalog(String id, String zh, String en, BiFunction<Integer, Double, ParticleOptions> factory) {
        this.id = id;
        this.zh = zh;
        this.en = en;
        this.factory = factory;
    }

    public ParticleOptions create(int rgb, double size) {
        return this.factory.apply(rgb, size);
    }

    public static ParticleCatalog byId(String id) {
        for (ParticleCatalog catalog : values()) {
            if (catalog.id.equals(id)) {
                return catalog;
            }
        }
        return DUST;
    }

    public static ParticleCatalog byIndex(int index) {
        ParticleCatalog[] values = values();
        if (index < 0 || index >= values.length) {
            return DUST;
        }
        return values[index];
    }

    public String display() {
        return this.zh + " / " + this.en;
    }
}
