# -*- coding: utf-8 -*-
import io

# TutorialState guide flag
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\TutorialState.java'
s = io.open(p, encoding='utf-8').read()
if 'guideSeen' not in s:
    s = s.replace('''    public static boolean seen() {''', '''    public static boolean guideSeen() {
        return Files.exists(FabricLoader.getInstance().getConfigDir()
                .resolve("particlepanel").resolve("guide_seen"));
    }

    public static void markGuideSeen() {
        try {
            Path path = FabricLoader.getInstance().getConfigDir()
                    .resolve("particlepanel").resolve("guide_seen");
            Files.createDirectories(path.getParent());
            Files.writeString(path, "1", StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // The guide stays available from the 教程 button.
        }
    }

    public static boolean seen() {''')
    io.open(p, 'w', encoding='utf-8').write(s)
    print('guide state added')

# FireworkScreen guide
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:220])
    s = s.replace(old, new)


rep('''    private final ShortcutConfig shortcuts = ShortcutConfig.get();''', '''    private final ShortcutConfig shortcuts = ShortcutConfig.get();
    private boolean guideActive;
    private int guideStep;''')

rep('''        this.show = Show.sample();
        this.selectedShot = 0;
        initializeOrigin(this.show);''', '''        this.show = Show.sample();
        this.selectedShot = 0;
        initializeOrigin(this.show);
        if (!TutorialState.guideSeen()) {
            this.guideActive = true;
            TutorialState.markGuideSeen();
        }''')

# draw guide after shortcuts dialog
rep('''            if (this.shortcutsOpen) {
                drawShortcutsDialog(graphics);
            }''', '''            if (this.shortcutsOpen) {
                drawShortcutsDialog(graphics);
            }
            if (this.guideActive) {
                drawGuide(graphics);
            }''')

# action: guide buttons + advance
rep('''        if (id.startsWith("sc:")) {
            this.rebindingAction = id.substring(3);
            return;
        }''', '''        if (id.startsWith("sc:")) {
            this.rebindingAction = id.substring(3);
            return;
        }
        if (id.equals("guide:next")) {
            advanceGuide();
            return;
        }
        if (id.equals("guide:exit")) {
            this.guideActive = false;
            return;
        }
        if (this.guideActive) {
            String target = guidePrefix();
            if (!target.isEmpty() && id.startsWith(target)) {
                advanceGuide();
            }
        }''')

# advance after drag release
rep('''            this.show.sort();
            this.selectedShot = this.show.shots.indexOf(shot);
            return true;''', '''            this.show.sort();
            this.selectedShot = this.show.shots.indexOf(shot);
            if (this.guideActive && this.guideStep == 1) {
                advanceGuide();
            }
            return true;''')

# tutorial action starts guide
rep('''            case "tutorial" -> {
                TutorialState.markSeen();
                client.setScreen(new TutorialScreen());
            }''', '''            case "tutorial" -> startGuide();''')

# helper methods before generateAiShow
rep('''    private boolean shouldSnapshot(String id) {''', '''    private static final String[][] GUIDE_STEPS = {
            {"① 添加烟花", "点击左侧烟花库中的任意一项，把它加入时间线。\\n也可以先在分类里挑一个节日。"},
            {"② 排时间线", "在底部时间线上左右拖动色块改时间，拖色块右边缘改持续时长。\\n滚轮或拖动滚动条可以平移视图。"},
            {"③ 调物理参数", "在右侧「物理效果」里调重力、碎屑、烟尘、金粉等。\\n数字可直接点击输入。"},
            {"④ 预览整场", "点下方「播放」预览整场。播放结束后会自动暂存当前时间线。"},
            {"⑤ 保存或导出", "点「导出」可生成带按钮的命令方块结构；点「AI编排」可让 AI 生成整场。"}
    };

    private void startGuide() {
        this.guideActive = true;
        this.guideStep = 0;
        TutorialState.markGuideSeen();
    }

    private String guidePrefix() {
        return switch (this.guideStep) {
            case 0 -> "fw:";
            case 2 -> "f:";
            case 3 -> "act:play";
            case 4 -> "act:export";
            default -> "";
        };
    }

    private void advanceGuide() {
        this.guideStep++;
        if (this.guideStep >= GUIDE_STEPS.length) {
            this.guideActive = false;
            this.status("教程完成，玩得开心！");
        }
    }

    private int[] guideTargetRect() {
        switch (this.guideStep) {
            case 0 -> {
                for (Hot hot : this.hots) {
                    if (hot.id.startsWith("fw:")) {
                        return new int[]{hot.x, hot.y, hot.w, hot.h};
                    }
                }
                return new int[]{this.presetListY, this.presetListY, 120, 80};
            }
            case 1 -> {
                return new int[]{this.timelineX, this.timelineY, this.timelineW, this.timelineH};
            }
            case 2 -> {
                return new int[]{this.editorScrollRect[0] - 300, this.editorY, 300, this.editorH};
            }
            case 3, 4 -> {
                for (Hot hot : this.hots) {
                    String prefix = this.guideStep == 3 ? "act:play" : "act:export";
                    if (hot.id.equals(prefix)) {
                        return new int[]{hot.x, hot.y, hot.w, hot.h};
                    }
                }
                return new int[]{this.width / 2 - 80, this.height - 80, 160, 30};
            }
            default -> {
                return new int[]{this.width / 2 - 100, this.height / 2 - 40, 200, 80};
            }
        }
    }

    private void drawGuide(GuiGraphicsExtractor g) {
        if (this.loadOpen || this.pickerOpen || this.exportOpen || this.exportChoiceOpen
                || this.aiOpen || this.shortcutsOpen) {
            return;
        }
        int[] rect = guideTargetRect();
        int x = Math.max(0, rect[0] - 3);
        int y = Math.max(0, rect[1] - 3);
        int w = Math.min(this.width - x, rect[2] + 6);
        int h = Math.min(this.height - y, rect[3] + 6);
        int dim = 0x99000000;
        g.fill(0, 0, this.width, y, dim);
        g.fill(0, y + h, this.width, this.height, dim);
        g.fill(0, y, x, y + h, dim);
        g.fill(x + w, y, this.width, y + h, dim);
        g.fill(x, y, x + w, y + 1, Ui.ACCENT2);
        g.fill(x, y + h - 1, x + w, y + h, Ui.ACCENT2);
        g.fill(x, y, x + 1, y + h, Ui.ACCENT2);
        g.fill(x + w - 1, y, x + w, y + h, Ui.ACCENT2);

        String[] step = GUIDE_STEPS[this.guideStep];
        int boxW = Math.min(340, this.width - 20);
        int boxH = 74;
        int bx = Math.max(6, Math.min(this.width - boxW - 6, x));
        int by = y + h + 8;
        if (by + boxH > this.height - 6) {
            by = Math.max(6, y - boxH - 8);
        }
        Ui.frame(g, bx, by, boxW, boxH, 0xF0141A26, Ui.ACCENT2);
        Ui.text(g, this.font, step[0], bx + 6, by + 5, Ui.ACCENT2);
        int lineY = by + 18;
        for (String line : step[1].split("\\n")) {
            Ui.text(g, this.font, Ui.fit(this.font, line, boxW - 12), bx + 6, lineY, Ui.TEXT);
            lineY += 11;
        }
        int btnY = by + boxH - 17;
        int nextW = 52;
        int exitW = 42;
        Ui.button(g, this.font, bx + 6, btnY, nextW, 12, "下一步", hover(bx + 6, btnY, nextW, 12), true);
        Ui.button(g, this.font, bx + boxW - exitW - 6, btnY, exitW, 12, "结束", hover(bx + boxW - exitW - 6, btnY, exitW, 12), true);
        hot("guide:next", bx + 6, btnY, nextW, 12);
        hot("guide:exit", bx + boxW - exitW - 6, btnY, exitW, 12);
        Ui.text(g, this.font, (this.guideStep + 1) + "/" + GUIDE_STEPS.length,
                bx + boxW - exitW - 10 - this.font.width("1/5"), by + 5, Ui.TEXT_DIM);
    }

    private boolean shouldSnapshot(String id) {''')

io.open(p, 'w', encoding='utf-8').write(s)
print('interactive guide added')
