// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.util.List;

/** Holiday / festival themes used to generate themed fireworks presets. */
public record Festival(String id, String zh, String en, int c1, int c2, int c3, String text) {
    public static final List<Festival> ALL = List.of(
            new Festival("spring", "春节", "Spring Festival", 0xFF3355, 0xFFD700, 0xFFFFFF, "新年快乐"),
            new Festival("lantern", "元宵", "Lantern Festival", 0xFF6633, 0xFFD700, 0xFF66CC, "元宵"),
            new Festival("dragonboat", "端午", "Dragon Boat", 0x33CC66, 0xFFD700, 0xFF3355, "端午安康"),
            new Festival("qixi", "七夕", "Qixi", 0xFF66CC, 0xAA66FF, 0x66CCFF, "七夕"),
            new Festival("midautumn", "中秋", "Mid-Autumn", 0xFFD700, 0xFFFFFF, 0x3399FF, "中秋"),
            new Festival("double9", "重阳", "Double Ninth", 0xFFD700, 0xFF8800, 0xFFFFFF, "重阳"),
            new Festival("national", "国庆", "National Day", 0xFF3355, 0xFFD700, 0xFF8800, "国庆"),
            new Festival("newyear", "元旦", "New Year", 0x66CCFF, 0xFFFFFF, 0xCCDDFF, "元旦"),
            new Festival("eve", "除夕", "New Year's Eve", 0xFF3355, 0xFFD700, 0xAA66FF, "除夕"),
            new Festival("valentine", "情人节", "Valentine", 0xFF3355, 0xFF66CC, 0xFFFFFF, "爱你"),
            new Festival("halloween", "万圣节", "Halloween", 0xFF8800, 0xAA66FF, 0x33FF66, "万圣"),
            new Festival("christmas", "圣诞节", "Christmas", 0xFF3355, 0x33FF66, 0xFFD700, "圣诞"),
            new Festival("thanksgiving", "感恩节", "Thanksgiving", 0xFF8800, 0xFFD700, 0xCC8844, "感恩"),
            new Festival("easter", "复活节", "Easter", 0xFFCCEE, 0xFFFF66, 0x99FF99, "复活节"),
            new Festival("mothers", "母亲节", "Mother's Day", 0xFF66CC, 0xFFFFFF, 0xFFD700, "妈妈"),
            new Festival("fathers", "父亲节", "Father's Day", 0x3399FF, 0xFFD700, 0xFFFFFF, "爸爸"),
            new Festival("children", "儿童节", "Children's Day", 0xFF66CC, 0xFFD700, 0x66FF66, "儿童节"),
            new Festival("teachers", "教师节", "Teachers' Day", 0xFFD700, 0xFF3355, 0xFFFFFF, "老师"),
            new Festival("birthday", "生日", "Birthday", 0xFF66CC, 0xFFD700, 0x66CCFF, "生日快乐"),
            new Festival("wedding", "婚礼", "Wedding", 0xFFFFFF, 0xFF66CC, 0xFFD700, "永远"),
            new Festival("graduation", "毕业", "Graduation", 0x66CCFF, 0xFFD700, 0xFFFFFF, "毕业"),
            new Festival("anniversary", "周年庆", "Anniversary", 0xFFD700, 0xFF3355, 0xAA66FF, "周年")
    );

    public static Festival byId(String id) {
        for (Festival festival : ALL) {
            if (festival.id.equals(id)) {
                return festival;
            }
        }
        return null;
    }
}
