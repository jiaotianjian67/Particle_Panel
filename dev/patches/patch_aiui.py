# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:200])
    s = s.replace(old, new)


rep('''    private boolean exportOpen;
    private boolean exportChoiceOpen;''', '''    private boolean exportOpen;
    private boolean exportChoiceOpen;
    private boolean aiOpen;
    private int aiDuration = 60;
    private int aiTheme;
    private int aiFestival;
    private int aiDensity = 1;
    private int aiScale = 1;
    private int aiPattern = 30;
    private boolean aiFinale = true;''')

rep('''            if (this.exportOpen) {
                drawExportDialog(graphics);
            }''', '''            if (this.exportOpen) {
                drawExportDialog(graphics);
            }
            if (this.aiOpen) {
                drawAiDialog(graphics);
            }''')

rep('''        ax = actionButton(g, ax, ay, 50, \"自动编排\", \"act:auto\", Ui.ACCENT);''',
    '''        ax = actionButton(g, ax, ay, 50, \"自动编排\", \"act:auto\", Ui.ACCENT);
        ax = actionButton(g, ax, ay, 50, \"AI编排\", \"act:ai\", Ui.ACCENT2);''')

rep('''            case \"stash\" -> {''', '''            case \"ai\" -> this.aiOpen = true;
            case \"ai:generate\" -> {
                ShowGenerator.Settings settings = new ShowGenerator.Settings();
                settings.durationSeconds = this.aiDuration;
                settings.theme = this.aiTheme;
                settings.festivalId = this.aiFestival <= 0 ? null
                        : FireworkRegistry.festivals().get(Math.min(this.aiFestival - 1, FireworkRegistry.festivals().size() - 1)).id();
                settings.density = this.aiDensity;
                settings.scale = this.aiScale;
                settings.patternPercent = this.aiPattern;
                settings.finale = this.aiFinale;
                Show generated = ShowGenerator.generate(settings);
                ShowStore.stash(this.show);
                this.show = generated;
                this.selectedShot = 0;
                this.editorScroll = 0;
                this.aiOpen = false;
                status(\"AI 已生成 \" + generated.shots.size() + \" 发 / \" + this.aiDuration + \"s：\" + generated.name);
            }
            case \"ai:cancel\" -> this.aiOpen = false;
            case \"stash\" -> {''')

# dialog drawing
rep('''    private void drawExportChoice(GuiGraphicsExtractor g) {''', '''    private void drawAiDialog(GuiGraphicsExtractor g) {
        int w = Math.min(380, this.width - 16);
        int h = Math.min(258, this.height - 16);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        Ui.frame(g, x, y, w, h, 0xFA141A26, Ui.ACCENT2);
        Ui.text(g, this.font, \"AI 编排烟花秀\", x + 8, y + 6, Ui.ACCENT2);
        Ui.text(g, this.font, \"设置后一键生成整场时间线\", x + 100, y + 6, Ui.TEXT_DIM);
        int ry = y + 22;
        int rowW = w - 16;
        String themeName = ShowGenerator.Theme.values()[Math.max(0, Math.min(ShowGenerator.Theme.values().length - 1, this.aiTheme))].zh;
        String festivalName = this.aiFestival <= 0 ? \"无\"
                : FireworkRegistry.festivals().get(Math.min(this.aiFestival - 1, FireworkRegistry.festivals().size() - 1)).zh();
        String densityName = switch (this.aiDensity) { case 0 -> \"稀疏\"; case 2 -> \"密集\"; default -> \"标准\"; };
        String scaleName = switch (this.aiScale) { case 0 -> \"小\"; case 2 -> \"大\"; default -> \"标准\"; };
        ry = aiRow(g, x + 8, ry, rowW, \"总时长\", this.aiDuration + \"s\", \"duration\");
        ry = aiRow(g, x + 8, ry, rowW, \"主题\", themeName, \"theme\");
        ry = aiRow(g, x + 8, ry, rowW, \"节日\", festivalName, \"festival\");
        ry = aiRow(g, x + 8, ry, rowW, \"密度\", densityName, \"density\");
        ry = aiRow(g, x + 8, ry, rowW, \"规模\", scaleName, \"scale\");
        ry = aiRow(g, x + 8, ry, rowW, \"图案占比\", this.aiPattern + \"%\", \"pattern\");
        int tw = rowW;
        Ui.toggle(g, this.font, x + 8, ry, tw, 11, \"结尾齐射\", this.aiFinale, hover(x + 8, ry, tw, 11));
        hot(\"ai:finale\", x + 8, ry, tw, 11);
        ry += 15;
        int by = y + h - 22;
        Ui.button(g, this.font, x + 8, by, 70, 15, \"生成整场\", hover(x + 8, by, 70, 15), true);
        Ui.button(g, this.font, x + w - 78, by, 70, 15, \"取消\", hover(x + w - 78, by, 70, 15), true);
        hot(\"ai:generate\", x + 8, by, 70, 15);
        hot(\"ai:cancel\", x + w - 78, by, 70, 15);
    }

    private int aiRow(GuiGraphicsExtractor g, int x, int y, int w, String label, String value, String field) {
        Ui.text(g, this.font, label, x, y + 1, Ui.TEXT_DIM);
        int bx = x + 62;
        int bw = w - 62;
        int btn = 12;
        int vw = bw - btn * 2 - 6;
        Ui.button(g, this.font, bx, y, btn, 11, \"-\", hover(bx, y, btn, 11), true);
        Ui.button(g, this.font, bx + btn + vw + 4, y, btn, 11, \"+\", hover(bx + btn + vw + 4, y, btn, 11), true);
        drawValueBox(g, bx + btn + 1, y, vw, 11, \"ai:\" + field, value, 0);
        hot(\"ai:\" + field + \":-1\", bx, y, btn, 11);
        hot(\"ai:\" + field + \":1\", bx + btn + vw + 4, y, btn, 11);
        return y + 14;
    }

    private void drawExportChoice(GuiGraphicsExtractor g) {''')

# mouse handling and escape
rep('''        if (this.exportOpen || this.exportChoiceOpen) {''', '''        if (this.aiOpen) {
            for (int i = this.hots.size() - 1; i >= 0; i--) {
                Hot hot = this.hots.get(i);
                if (!hot.id.startsWith(\"ai:\")) {
                    continue;
                }
                if (mx >= hot.x && mx < hot.x + hot.w && my >= hot.y && my < hot.y + hot.h) {
                    action(hot.id);
                    return true;
                }
            }
            return true;
        }
        if (this.exportOpen || this.exportChoiceOpen) {''')
rep('''            if (this.exportChoiceOpen) {''', '''            if (this.aiOpen) {
                this.aiOpen = false;
                return true;
            }
            if (this.exportChoiceOpen) {''')

# action adjustments for ai rows
rep('''        if (id.startsWith(\"cat:\")) {''', '''        if (id.startsWith(\"ai:\")) {
            String[] parts = id.split(\":\");
            if (parts.length == 3) {
                int direction = parseInt(parts[2], 1);
                switch (parts[1]) {
                    case \"duration\" -> this.aiDuration = (int) clamp(this.aiDuration + direction * 10, 10, 600);
                    case \"theme\" -> this.aiTheme = (this.aiTheme + direction + ShowGenerator.Theme.values().length)
                            % ShowGenerator.Theme.values().length;
                    case \"festival\" -> this.aiFestival = (this.aiFestival + direction + FireworkRegistry.festivals().size() + 1)
                            % (FireworkRegistry.festivals().size() + 1);
                    case \"density\" -> this.aiDensity = (this.aiDensity + direction + 3) % 3;
                    case \"scale\" -> this.aiScale = (this.aiScale + direction + 3) % 3;
                    case \"pattern\" -> this.aiPattern = (int) clamp(this.aiPattern + direction * 10, 0, 100);
                    default -> {
                    }
                }
            } else if (\"ai:finale\".equals(id)) {
                this.aiFinale = !this.aiFinale;
            }
            return;
        }
        if (id.startsWith(\"cat:\")) {''')

io.open(p, 'w', encoding='utf-8').write(s)
print('AI UI added')
