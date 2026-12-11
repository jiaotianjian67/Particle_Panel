// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.ui;

import com.particlepanel.ParticlePanelClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Multi-page in-game tutorial for first-time users. */
public class TutorialScreen extends Screen {
    private static final String[][] PAGES = {
            {
                    "欢迎使用 ParticlePanel",
                    "这是一个基于 AnotherColorBlock（ParticleEx）的客户端粒子模组。",
                    "",
                    "· 按 P 打开「粒子面板」：自由组合形状、颜色、运动。",
                    "· 面板底部点「烟花秀」，或输入 /fireworks：编辑整场烟花演出。",
                    "· 烟花秀包含 600+ 个预设、22 个节日模板、文字烟花与 AI 编排。",
                    "· 界面打开时世界不会暂停；ESC 关闭。",
                    "· 新手建议先看后面的页面，每页讲一个功能。"
            },
            {
                    "粒子面板：组合层",
                    "左侧是 14 个形状预设，点一下即可加入中间的组合层。",
                    "",
                    "· 同一场景可以叠加任意多层（烟花 + 心形 + 文字…）。",
                    "· 点击某一层 → 右侧编辑它的参数。",
                    "· 复制 / 删除 / 上移 / 下移 调整层顺序。",
                    "· 每层可单独启用/停用。",
                    "",
                    "右侧参数：粒子类型、颜色模式、半径、数量、大小、寿命、运动方式、偏移等。"
            },
            {
                    "烟花秀：烟花库",
                    "左侧烟花库按分类浏览：球形 / 环形 / 图案 / 特效 / 组合 / 地面 / 火箭 / 文字 / 节日。",
                    "",
                    "· 每行左侧是预渲染缩略图，右侧是名字。",
                    "· 点击一行 → 加入时间线并选中。",
                    "· 分类「节日」下有 22 个节日，每个节日 20 个专属配色/文字预设。",
                    "· 在「节日」分类中可用上方的 < 节日名 > 切换。",
                    "",
                    "右侧可以改这一发的所有参数，并可「预览这一发」立即在游戏里看效果。"
            },
            {
                    "时间线：剪辑式操作",
                    "底部时间线每个色块代表一发烟花，色块上写的是「时长 X 秒」。",
                    "",
                    "· 按住色块左右拖动 → 改发射时间。",
                    "· 按住色块的右边缘拖动 → 改这一发的持续时间。",
                    "· 单击选中；标题栏：复制 / 删除 / 预览 / 暂存 / 恢复。",
                    "· - / + 缩放显示范围；红色竖线是播放头。",
                    "· 多条轨道自动错开，避免色块互相遮挡。"
            },
            {
                    "镜头参数与物理",
                    "右侧从上到下：",
                    "· 预设 / 类型 / 颜色（只读信息）。",
                    "· 时间、时长（秒）、尺寸。",
                    "· 偏移 X/Y/Z：相对演出原点的位置。",
                    "· 随机 X/Y/Z：每次播放时在该范围内随机取点。",
                    "· 物理效果：重力、闪烁、尾焰、碎屑、烟尘、金粉（0~2.5 倍）。",
                    "· 开关：升空尾迹 / 爆炸音效 / 启用该发。",
                    "",
                    "所有数字都可以点击输入，也可用 - / + 微调；重力调到 2 会明显下坠，调到 0 则悬浮。"
            },
            {
                    "颜色、文字与取色器",
                    "· 打开「自定义颜色」后可添加最多 5 个颜色关键帧。",
                    "· 点击色块打开取色器：RGB 渐变条、HEX 输入、16 色快捷面板。",
                    "· 颜色会沿这一发的寿命平滑过渡。",
                    "",
                    "文字烟花（文字分类或节日文字）：",
                    "· 在「文本」栏输入内容，支持中文，最多 24 字。",
                    "· 点「例」按钮快速切换 LOVE / 2026 / 你好 / 新年快乐 等。",
                    "· 文字会按点阵爆炸，并带闪光与火花。"
            },
            {
                    "预览、暂存与存档",
                    "· 「预览这一发」：立即在当前原点播放选中的一发。",
                    "· 「播放」/「预览」：播放整场；结束时自动暂存当前时间线。",
                    "· 「暂存」：手动保存到 config/particlepanel/stash.json。",
                    "· 「恢复」：回到上次预览/暂存版本，改坏了可回滚。",
                    "· 「保存 / 读取」：命名存档，存在 config/particlepanel/shows/。",
                    "",
                    "暂存和命名存档互不覆盖，可以放心实验。"
            },
            {
                    "AI 编排与节日",
                    "点底部「AI编排」：设置总时长、主题、节日、密度、规模、图案占比、是否齐射。",
                    "",
                    "· 主题：浪漫 / 震撼 / 喜庆 / 梦幻 / 科技 / 自然。",
                    "· 节日：从 22 个节日中选一个，生成器会优先使用该节日的专属预设和文字。",
                    "· 图案占比：心形/星形/文字等图案类烟花出现的比例。",
                    "· 结尾齐射：在最后几秒密集放大招。",
                    "",
                    "生成后可继续在时间线手动调整，满意后保存或导出。"
            },
            {
                    "导出命令方块结构",
                    "底部「导出」有两种格式：",
                    "· 原版结构 .nbt：/place template minecraft:<名字>，或用结构方块加载。",
                    "· Litematica 投影 .litematic：自动放到 schematics/ 目录。",
                    "",
                    "导出后召唤指令会自动复制到剪贴板（/ppanelplay …）。",
                    "结构里有按钮 + 命令方块，按下按钮，服务端会把整场演出广播给所有装模组的客户端。",
                    "",
                    "要求：服务端安装 ParticlePanel + ParticleEx；客户端安装 ParticlePanel + ParticleEx。"
            },
            {
                    "命令、联机与性能",
                    "命令：/ppanel（粒子面板）、/fireworks（烟花秀）、/ppanelplay（服务端复刻，命令方块用）。",
                    "",
                    "· 粒子只在本客户端渲染；导出的命令方块演出会发给所有装模组的客户端。",
                    "· 单发约 900~1800 粒子，30 发/分钟级别的演出同时上万粒子，仍受 32000 粒子上限保护。",
                    "· 卡顿时可调低「尺寸」「数量」或减少镜头；「清空粒子」立即清理。",
                    "· 粒子可能会被方块遮挡，播放前请站在开阔地、面向天空。",
                    "",
                    "祝你放一场漂亮的烟花！"
            }
    };

    private final List<Hot> hots = new ArrayList<>();
    private int page;
    private final Runnable onClose;
    private int mouseX;
    private int mouseY;

    public TutorialScreen() {
        this(null);
    }

    public TutorialScreen(Runnable onClose) {
        super(Component.literal("ParticlePanel 教程"));
        this.onClose = onClose;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xC0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.hots.clear();
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        int w = Math.min(560, this.width - 16);
        int h = Math.min(350, this.height - 16);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        Ui.frame(graphics, x, y, w, h, Ui.PANEL_BG, Ui.BORDER);
        graphics.fill(x + 1, y + 1, x + w - 1, y + 18, 0xFF1A2030);
        Ui.text(graphics, this.font, "新手教程", x + 6, y + 5, Ui.ACCENT2);
        Ui.text(graphics, this.font, "第 " + (this.page + 1) + " / " + PAGES.length + " 页",
                x + w - 6 - Ui.textWidth(this.font, "第 10 / 10 页"), y + 5, Ui.TEXT_DIM);

        String[] pageData = PAGES[this.page];
        int cy = y + 24;
        for (int i = 0; i < pageData.length; i++) {
            String line = pageData[i];
            int color = i == 0 ? Ui.ACCENT2 : Ui.TEXT;
            if (i == 0) {
                Ui.text(graphics, this.font, line, x + 8, cy, color);
                cy += 14;
            } else if (line.isEmpty()) {
                cy += 5;
            } else {
                for (String wrapped : wrap(line, w - 18)) {
                    Ui.text(graphics, this.font, wrapped, x + 8, cy, color);
                    cy += 11;
                }
            }
        }

        int by = y + h - 22;
        boolean canPrev = this.page > 0;
        boolean canNext = this.page < PAGES.length - 1;
        Ui.button(graphics, this.font, x + 8, by, 54, 15, "< 上一页", canPrev && hover(x + 8, by, 54, 15), canPrev);
        Ui.button(graphics, this.font, x + 66, by, 54, 15, "下一页 >", canNext && hover(x + 66, by, 54, 15), canNext);
        if (canPrev) {
            hot("tut:prev", x + 8, by, 54, 15);
        }
        if (canNext) {
            hot("tut:next", x + 66, by, 54, 15);
        }
        Ui.button(graphics, this.font, x + w - 70, by, 62, 15, "关闭", hover(x + w - 70, by, 62, 15), true);
        hot("tut:close", x + w - 70, by, 62, 15);
    }

    private List<String> wrap(String line, int width) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (Ui.textWidth(this.font, current.toString() + c) > width && current.length() > 0) {
                out.add(current.toString());
                current.setLength(0);
            }
            current.append(c);
        }
        if (current.length() > 0) {
            out.add(current.toString());
        }
        return out;
    }

    private void hot(String id, int x, int y, int w, int h) {
        this.hots.add(new Hot(id, x, y, w, h));
    }

    private boolean hover(int x, int y, int w, int h) {
        return this.mouseX >= x && this.mouseX < x + w && this.mouseY >= y && this.mouseY < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return true;
        }
        for (int i = this.hots.size() - 1; i >= 0; i--) {
            Hot hot = this.hots.get(i);
            if (event.x() >= hot.x && event.x() < hot.x + hot.w && event.y() >= hot.y && event.y() < hot.y + hot.h) {
                switch (hot.id) {
                    case "tut:prev" -> this.page = Math.max(0, this.page - 1);
                    case "tut:next" -> this.page = Math.min(PAGES.length - 1, this.page + 1);
                    default -> close();
                }
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            close();
            return true;
        }
        if (event.key() == 262) {
            this.page = Math.min(PAGES.length - 1, this.page + 1);
            return true;
        }
        if (event.key() == 263) {
            this.page = Math.max(0, this.page - 1);
            return true;
        }
        return super.keyPressed(event);
    }

    private void close() {
        Minecraft client = Minecraft.getInstance();
        if (this.onClose != null) {
            this.onClose.run();
        } else {
            client.setScreen(null);
        }
    }

    private record Hot(String id, int x, int y, int w, int h) {
    }
}
