// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

/**
 * Fireworks families inspired by real-world shell types (peony, chrysanthemum, willow,
 * palm, crown, pistil, ...) and by classic Minecraft particle firework effects.
 */
public enum FireworkFamily {
    PEONY("牡丹", "Peony", "球形"),
    CHRYSANTHEMUM("菊花", "Chrysanthemum", "球形"),
    WILLOW("柳树", "Willow", "球形"),
    CROWN("银冠", "Crown", "球形"),
    NEBULA("星云", "Nebula", "球形"),
    BEES("蜂群", "Bees", "球形"),
    DANDELION("蒲公英", "Dandelion", "球形"),
    STROBE("闪烁", "Strobe", "球形"),
    CRACKLE("爆裂", "Crackle", "球形"),
    COLOR_CHANGE("变色", "Color Change", "球形"),
    JELLYFISH("水母", "Jellyfish", "球形"),

    PISTIL("环蕊", "Pistil", "环形"),
    RING("圆环", "Ring", "环形"),
    DOUBLE_RING("双环", "Double Ring", "环形"),
    TRIPLE_RING("三环", "Triple Ring", "环形"),
    SATURN("土星", "Saturn", "环形"),

    HEART("心形", "Heart", "图案"),
    STAR5("五角星", "Star", "图案"),
    STAR6("六角星", "Star 6", "图案"),
    CROSS("十字", "Cross", "图案"),
    X_CROSS("交叉", "X Cross", "图案"),
    SNOWFLAKE("雪花", "Snowflake", "图案"),
    SMILEY("笑脸", "Smiley", "图案"),
    BUTTERFLY("蝴蝶", "Butterfly", "图案"),
    ROSE("玫瑰", "Rose", "图案"),
    LOTUS("莲花", "Lotus", "图案"),
    CUBE("立方", "Cube", "图案"),
    GALAXY("银河", "Galaxy", "图案"),
    SPIRAL("螺旋", "Spiral", "图案"),

    PALM("椰树", "Palm", "特效"),
    WATERFALL("瀑布", "Waterfall", "特效"),
    PEACOCK("孔雀", "Peacock", "特效"),
    FAN("扇面", "Fan", "特效"),
    PINWHEEL("风车", "Pinwheel", "特效"),
    WAVE("波浪", "Wave", "特效"),
    TORNADO("龙卷", "Tornado", "特效"),

    BALL_IN_BALL("球中球", "Ball in Ball", "组合"),
    DOUBLE_BURST("双层爆", "Double Burst", "组合"),
    TRIPLE_BURST("三层爆", "Triple Burst", "组合"),

    VOLCANO("火山", "Volcano", "地面"),
    FOUNTAIN("喷泉", "Fountain", "地面"),

    COMET("彗星", "Comet", "火箭"),
    METEOR("流星", "Meteor", "火箭"),
    ROCKET("火箭", "Rocket", "火箭"),

    CROSSETTE("十字裂变", "Crossette", "特效"),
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

    TEXT("文字", "Text", "文字");

    public static final String[] CATEGORIES = {"球形", "环形", "图案", "特效", "组合", "地面", "火箭", "文字", "节日"};

    public final String zh;
    public final String en;
    public final String category;

    FireworkFamily(String zh, String en, String category) {
        this.zh = zh;
        this.en = en;
        this.category = category;
    }

    public String display() {
        return this.zh;
    }
}
