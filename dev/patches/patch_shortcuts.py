# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:220])
    s = s.replace(old, new)


rep('''            if (this.aiOpen) {
                drawAiDialog(graphics);
            }''', '''            if (this.aiOpen) {
                drawAiDialog(graphics);
            }
            if (this.shortcutsOpen) {
                drawShortcutsDialog(graphics);
            }''')

# footer keybinding button
rep('''        int pickW = 58;
        int pickX = loopX - pickW - 3;
        Ui.button(g, this.font, pickX, oy, pickW, 13, "视角取点", hover(pickX, oy, pickW, 13), true);
        hot("act:pick", pickX, oy, pickW, 13);''', '''        int pickW = 58;
        int pickX = loopX - pickW - 3;
        Ui.button(g, this.font, pickX, oy, pickW, 13, "视角取点", hover(pickX, oy, pickW, 13), true);
        hot("act:pick", pickX, oy, pickW, 13);
        int keyX = pickX - 34;
        Ui.button(g, this.font, keyX, oy, 31, 13, "键位", hover(keyX, oy, 31, 13), true);
        hot("act:shortcuts", keyX, oy, 31, 13);''')

# action cases + snapshot at top of action
rep('''    private void action(String id) {
        if (id.equals("exp:close")) {''', '''    private void action(String id) {
        if (shouldSnapshot(id)) {
            pushUndo();
        }
        if (id.equals("sc:close")) {
            this.shortcutsOpen = false;
            return;
        }
        if (id.startsWith("sc:")) {
            this.rebindingAction = id.substring(3);
            return;
        }
        if (id.equals("exp:close")) {''')

rep('''            case "ai" -> this.aiOpen = true;''', '''            case "ai" -> this.aiOpen = true;
            case "shortcuts" -> this.shortcutsOpen = true;''')

# helpers before showExportResult
rep('''    private void generateAiShow() {''', '''    private boolean shouldSnapshot(String id) {
        return id.startsWith("fw:") || id.startsWith("shot:") || id.startsWith("f:")
                || id.startsWith("cp:") || id.startsWith("tgl:") || id.startsWith("shot:dup")
                || "ai:generate".equals(id) || "btn".equals(id);
    }

    private void pushUndo() {
        try {
            this.undoStack.push(ShowCodec.compact(this.show));
            while (this.undoStack.size() > 40) {
                this.undoStack.removeLast();
            }
            this.redoStack.clear();
        } catch (RuntimeException ignored) {
            // Best effort.
        }
    }

    private void undo() {
        if (this.undoStack.isEmpty()) {
            status("没有可撤销的操作");
            return;
        }
        try {
            this.redoStack.push(ShowCodec.compact(this.show));
            Show previous = ShowCodec.fromJson(this.undoStack.pop());
            if (previous != null) {
                this.show = previous;
                this.selectedShot = Math.min(this.selectedShot, Math.max(0, this.show.shots.size() - 1));
                status("已撤销");
            }
        } catch (RuntimeException e) {
            status("撤销失败：" + e.getMessage());
        }
    }

    private void redo() {
        if (this.redoStack.isEmpty()) {
            status("没有可重做的操作");
            return;
        }
        try {
            this.undoStack.push(ShowCodec.compact(this.show));
            Show next = ShowCodec.fromJson(this.redoStack.pop());
            if (next != null) {
                this.show = next;
                this.selectedShot = Math.min(this.selectedShot, Math.max(0, this.show.shots.size() - 1));
                status("已重做");
            }
        } catch (RuntimeException e) {
            status("重做失败：" + e.getMessage());
        }
    }

    private void copySelectedShot() {
        Shot shot = selectedShot();
        if (shot == null) {
            status("没有选中的镜头");
            return;
        }
        this.copiedShot = shot.copy();
        status("已复制镜头：" + shot.preset().zh);
    }

    private void pasteShot() {
        if (this.copiedShot == null) {
            status("剪贴板里没有镜头");
            return;
        }
        pushUndo();
        Shot shot = this.copiedShot.copy();
        int base = selectedShot() == null ? 0 : selectedShot().time;
        shot.time = base + 10;
        this.show.shots.add(shot);
        this.show.sort();
        this.selectedShot = this.show.shots.indexOf(shot);
        status("已粘贴镜头");
    }

    private void deleteSelectedShot() {
        if (selectedShot() == null) {
            status("没有选中的镜头");
            return;
        }
        pushUndo();
        this.show.shots.remove(this.selectedShot);
        this.selectedShot = Math.max(0, this.selectedShot - 1);
        status("已删除镜头");
    }

    private void drawShortcutsDialog(GuiGraphicsExtractor g) {
        int w = Math.min(360, this.width - 16);
        int h = Math.min(240, this.height - 16);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        Ui.frame(g, x, y, w, h, 0xFA141A26, Ui.ACCENT2);
        Ui.text(g, this.font, "快捷键（点击一行后按新按键）", x + 8, y + 6, Ui.ACCENT2);
        int ry = y + 22;
        for (int i = 0; i < ShortcutConfig.ACTIONS.length; i++) {
            String action = ShortcutConfig.ACTIONS[i];
            boolean rebinding = action.equals(this.rebindingAction);
            boolean hov = hover(x + 6, ry, w - 12, 16);
            Ui.frame(g, x + 6, ry, w - 12, 16, rebinding ? 0xFF2A4A33 : (hov ? Ui.BTN_HOVER : Ui.BTN), Ui.BORDER);
            Ui.text(g, this.font, ShortcutConfig.LABELS[i], x + 10, ry + 3, Ui.TEXT);
            String keyText = rebinding ? "按新键…" : this.shortcuts.display(action);
            Ui.text(g, this.font, keyText, x + w - 14 - this.font.width(keyText), ry + 3, rebinding ? Ui.OK : Ui.ACCENT2);
            hot("sc:" + action, x + 6, ry, w - 12, 16);
            ry += 18;
        }
        int by = y + h - 20;
        Ui.button(g, this.font, x + w - 70, by, 62, 14, "关闭", hover(x + w - 70, by, 62, 14), true);
        hot("sc:close", x + w - 70, by, 62, 14);
    }

    private void generateAiShow() {''')

# keyPressed: rebinding, shortcuts, undo etc.
rep('''    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (this.editKey != null) {''', '''    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (this.shortcutsOpen && this.rebindingAction != null) {
            if (key != 256) {
                this.shortcuts.bind(this.rebindingAction, key,
                        (event.modifiers() & org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL) != 0);
                this.rebindingAction = null;
            }
            return true;
        }
        if (this.editKey != null) {''')

rep('''        if (event.isEscape()) {
            if (this.aiOpen) {''', '''        if (!this.shortcutsOpen && !this.pickerOpen && !this.loadOpen && !this.exportOpen
                && !this.exportChoiceOpen && !this.aiOpen) {
            ShortcutConfig shortcuts = ShortcutConfig.get();
            if (shortcuts.matches("delete", key, event.modifiers())) {
                deleteSelectedShot();
                return true;
            }
            if (shortcuts.matches("copy", key, event.modifiers())) {
                copySelectedShot();
                return true;
            }
            if (shortcuts.matches("paste", key, event.modifiers())) {
                pasteShot();
                return true;
            }
            if (shortcuts.matches("duplicate", key, event.modifiers())) {
                copySelectedShot();
                pasteShot();
                return true;
            }
            if (shortcuts.matches("save", key, event.modifiers())) {
                this.show.clampValues();
                status(ShowStore.save(this.show) ? "已保存" : "保存失败");
                return true;
            }
            if (shortcuts.matches("undo", key, event.modifiers())) {
                undo();
                return true;
            }
            if (shortcuts.matches("redo", key, event.modifiers())) {
                redo();
                return true;
            }
            if (shortcuts.matches("play", key, event.modifiers())) {
                doAction(ShowRunner.isPlaying() ? "stop" : "play");
                return true;
            }
        }
        if (this.shortcutsOpen) {
            if (event.isEscape()) {
                this.shortcutsOpen = false;
                return true;
            }
            return true;
        }
        if (event.isEscape()) {
            if (this.aiOpen) {''')

# snapshot on clip drag start
rep('''                this.dragShot = shot;
                this.dragMode = (mx >= cx + cw - 6) ? 1 : 0;
                return true;''', '''                pushUndo();
                this.dragShot = shot;
                this.dragMode = (mx >= cx + cw - 6) ? 1 : 0;
                return true;''')

# snapshot on text/field commit
rep('''        String key = this.editKey;
        String text = this.editBuffer.trim();
        this.editKey = null;''', '''        String key = this.editKey;
        String text = this.editBuffer.trim();
        this.editKey = null;
        try {
            if (!text.equals(this.editBuffer)) {
                pushUndo();
            }
        } catch (RuntimeException ignored) {
            // Best effort.
        }''')

io.open(p, 'w', encoding='utf-8').write(s)
print('shortcuts integrated')
