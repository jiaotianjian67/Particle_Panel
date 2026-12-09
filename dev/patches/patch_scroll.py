# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:220])
    s = s.replace(old, new)


rep('''    private int timelineTrackW;
    private int[] timelineLanes = new int[0];''', '''    private int timelineTrackW;
    private int timelineOffset;
    private final int[] libraryScrollRect = new int[4];
    private final int[] editorScrollRect = new int[4];
    private final int[] timelineScrollRect = new int[4];
    private int scrollDrag;
    private int[] timelineLanes = new int[0];''')

# library scrollbar
rep('''        g.disableScissor();
        drawScrollBar(g, x + w - 3, listY, 2, listH, this.presetScroll, this.presetMaxScroll, total);
    }''', '''        g.disableScissor();
        this.libraryScrollRect[0] = x + w - 6;
        this.libraryScrollRect[1] = listY;
        this.libraryScrollRect[2] = 6;
        this.libraryScrollRect[3] = listH;
        drawScrollBar(g, x + w - 6, listY, 6, listH, this.presetScroll, this.presetMaxScroll, total);
    }''')

# editor scrollbar
rep('''        g.disableScissor();
        drawScrollBar(g, x + w - 3, listY, 2, listH, this.editorScroll, this.editorMaxScroll, contentHeight);
    }''', '''        g.disableScissor();
        this.editorScrollRect[0] = x + w - 6;
        this.editorScrollRect[1] = listY;
        this.editorScrollRect[2] = 6;
        this.editorScrollRect[3] = listH;
        drawScrollBar(g, x + w - 6, listY, 6, listH, this.editorScroll, this.editorMaxScroll, contentHeight);
    }''')

# scrollbar drawing
rep('''    private void drawScrollBar(GuiGraphicsExtractor g, int x, int y, int w, int h, int scroll, int maxScroll, int total) {
        if (maxScroll <= 0 || total <= 0) {
            return;
        }
        g.fill(x, y, x + w, y + h, 0x33000000);
        int barH = Math.max(8, (int) ((long) h * h / total));
        int barY = y + (int) ((long) (h - barH) * scroll / maxScroll);
        g.fill(x, barY, x + w, barY + barH, Ui.BORDER_LIGHT);
    }''', '''    private void drawScrollBar(GuiGraphicsExtractor g, int x, int y, int w, int h, int scroll, int maxScroll, int total) {
        g.fill(x, y, x + w, y + h, 0x66000000);
        if (maxScroll <= 0 || total <= 0 || h <= 0) {
            return;
        }
        int barH = Math.max(10, (int) ((long) h * h / total));
        int barY = y + (int) ((long) (h - barH) * scroll / maxScroll);
        g.fill(x, barY, x + w, barY + barH, 0xFF8FA6C8);
        g.fill(x, barY, x + w, barY + 1, 0xFFFFFFFF);
        g.fill(x, barY + barH - 1, x + w, barY + barH, 0xFF51627E);
    }

    private static boolean inRect(int[] rect, double mx, double my) {
        return rect[2] > 0 && mx >= rect[0] - 1 && mx < rect[0] + rect[2] + 1
                && my >= rect[1] && my < rect[1] + rect[3];
    }

    private void updateScroll(int target, double mx, double my) {
        if (target == 1 && this.libraryScrollRect[3] > 0) {
            double t = (my - this.libraryScrollRect[1]) / Math.max(1, this.libraryScrollRect[3]);
            this.presetScroll = (int) clamp(t * this.presetMaxScroll, 0, this.presetMaxScroll);
        } else if (target == 2 && this.editorScrollRect[3] > 0) {
            double t = (my - this.editorScrollRect[1]) / Math.max(1, this.editorScrollRect[3]);
            this.editorScroll = (int) clamp(t * this.editorMaxScroll, 0, this.editorMaxScroll);
        } else if (target == 3) {
            int end = timelineEnd();
            int span = this.timelineSpan > 0 ? Math.min(this.timelineSpan, end) : end;
            if (end > span && this.timelineScrollRect[2] > 0) {
                double t = (mx - this.timelineScrollRect[0]) / Math.max(1, this.timelineScrollRect[2]);
                this.timelineOffset = (int) clamp(t * (end - span), 0, end - span);
            }
        }
    }''')

# timeline drawing: offset/span + horizontal bar
rep('''        int end = timelineEnd();
        Ui.text(g, this.font, Ui.fmt(end / 20.0, 1) + "s", zoomX + 14, y + 3, Ui.TEXT_DIM);

        Shot selInfo = selectedShot();''', '''        int end = timelineEnd();
        int span = this.timelineSpan > 0 ? Math.min(this.timelineSpan, end) : end;
        span = Math.max(40, span);
        this.timelineOffset = clamp(this.timelineOffset, 0, Math.max(0, end - span));
        Ui.text(g, this.font, Ui.fmt(span / 20.0, 1) + "s", zoomX + 14, y + 3, Ui.TEXT_DIM);

        Shot selInfo = selectedShot();''')

rep('''        this.timelineTrackW = trackW;
        this.timelineScale = trackW / (double) Math.max(1, end);
        g.fill(trackX, trackY, trackX + trackW, trackY + trackH, 0xFF12161F);''', '''        this.timelineTrackW = trackW;
        this.timelineScale = trackW / (double) Math.max(1, span);
        g.fill(trackX, trackY, trackX + trackW, trackY + trackH, 0xFF12161F);''')

rep('''        for (int tick = 0; tick <= end; tick += step) {
            int tx = trackX + (int) (tick * this.timelineScale);
            boolean major = tick % (step * 5) == 0;
            g.fill(tx, trackY, tx + 1, trackY + (major ? 6 : 3), major ? 0xFF6E7E9E : 0xFF3A4560);
            if (major && tx + 18 < trackX + trackW) {
                Ui.text(g, this.font, (tick / 20) + "s", tx + 2, trackY + 1, Ui.TEXT_DIM);
            }
        }''', '''        int firstTick = (this.timelineOffset / step) * step;
        for (int tick = firstTick; tick <= this.timelineOffset + span; tick += step) {
            int tx = trackX + (int) ((tick - this.timelineOffset) * this.timelineScale);
            if (tx < trackX || tx > trackX + trackW) {
                continue;
            }
            boolean major = tick % (step * 5) == 0;
            g.fill(tx, trackY, tx + 1, trackY + (major ? 6 : 3), major ? 0xFF6E7E9E : 0xFF3A4560);
            if (major && tx + 18 < trackX + trackW) {
                Ui.text(g, this.font, (tick / 20) + "s", tx + 2, trackY + 1, Ui.TEXT_DIM);
            }
        }''')

rep('''            int cx = trackX + (int) (shot.time * this.timelineScale);''', '''            int cx = trackX + (int) ((shot.time - this.timelineOffset) * this.timelineScale);''')
rep('''        int head = ShowRunner.isPlaying() ? ShowRunner.age() : (selectedShot() == null ? 0 : selectedShot().time);
        int hx = trackX + (int) (head * this.timelineScale);
        g.fill(hx, trackY, hx + 1, trackY + trackH, 0xFFFF6688);
        g.disableScissor();''', '''        int head = ShowRunner.isPlaying() ? ShowRunner.age() : (selectedShot() == null ? 0 : selectedShot().time);
        int hx = trackX + (int) ((head - this.timelineOffset) * this.timelineScale);
        g.fill(hx, trackY, hx + 1, trackY + trackH, 0xFFFF6688);
        g.disableScissor();
        this.timelineScrollRect[0] = trackX;
        this.timelineScrollRect[1] = y + h - 6;
        this.timelineScrollRect[2] = trackW;
        this.timelineScrollRect[3] = 4;
        if (end > span) {
            int barY = y + h - 6;
            g.fill(trackX, barY, trackX + trackW, barY + 4, 0x66000000);
            int thumbW = Math.max(14, (int) ((long) trackW * span / end));
            int barX = trackX + (int) ((long) (trackW - thumbW) * this.timelineOffset / Math.max(1, end - span));
            g.fill(barX, barY, barX + thumbW, barY + 4, 0xFF8FA6C8);
        }''')

# clipAt uses offset
rep('''            int cx = this.timelineTrackX + (int) (shot.time * this.timelineScale);''', '''            int cx = this.timelineTrackX + (int) ((shot.time - this.timelineOffset) * this.timelineScale);''')

# mouseClicked scrollbar check after dialogs, before timeline
rep('''        if (this.editKey != null) {
            commitEdit();
        }
        if (mx >= this.timelineTrackX''', '''        if (this.editKey != null) {
            commitEdit();
        }
        if (inRect(this.libraryScrollRect, mx, my)) {
            this.scrollDrag = 1;
            updateScroll(1, mx, my);
            return true;
        }
        if (inRect(this.editorScrollRect, mx, my)) {
            this.scrollDrag = 2;
            updateScroll(2, mx, my);
            return true;
        }
        if (inRect(this.timelineScrollRect, mx, my)) {
            this.scrollDrag = 3;
            updateScroll(3, mx, my);
            return true;
        }
        if (mx >= this.timelineTrackX''')

# mouseDragged scrollbar
rep('''    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.dragShot != null && event.button() == 0) {''', '''    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.scrollDrag > 0) {
            updateScroll(this.scrollDrag, event.x(), event.y());
            return true;
        }
        if (this.dragShot != null && event.button() == 0) {''')

# mouseReleased reset scrollDrag
rep('''    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.dragShot != null) {''', '''    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.scrollDrag > 0) {
            this.scrollDrag = 0;
            return true;
        }
        if (this.dragShot != null) {''')

# wheel handler rewrite
rep('''    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int delta = (int) Math.round(scrollY * 14);
        if (this.loadOpen) {
            this.dialogScroll = Math.max(0, this.dialogScroll - delta);
            return true;
        }
        if (this.pickerOpen) {
            return true;
        }
        if (this.mouseY >= this.presetListY && this.mouseY < this.presetListY + this.presetListH) {
            this.presetScroll = clamp(this.presetScroll - delta, 0, this.presetMaxScroll);
            return true;
        }
        if (this.mouseY >= this.editorY && this.mouseY < this.editorY + this.editorH) {
            this.editorScroll = clamp(this.editorScroll - delta, 0, this.editorMaxScroll);
            return true;
        }
        return true;
    }''', '''    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int delta = (int) Math.round(scrollY * 28);
        double mx = x;
        double my = y;
        if (this.loadOpen) {
            this.dialogScroll = clamp(this.dialogScroll - delta, 0, Math.max(0, this.dialogScroll + 2000));
            return true;
        }
        if (this.pickerOpen || this.aiOpen || this.exportOpen || this.exportChoiceOpen) {
            return true;
        }
        if (inRect(this.libraryScrollRect, mx, my) || (my >= this.presetListY && my < this.presetListY + this.presetListH)) {
            this.presetScroll = clamp(this.presetScroll - delta, 0, this.presetMaxScroll);
            return true;
        }
        if (inRect(this.editorScrollRect, mx, my) || (my >= this.editorY && my < this.editorY + this.editorH)) {
            this.editorScroll = clamp(this.editorScroll - delta, 0, this.editorMaxScroll);
            return true;
        }
        if (my >= this.timelineY && my < this.timelineY + this.timelineH) {
            int end = timelineEnd();
            int span = this.timelineSpan > 0 ? Math.min(this.timelineSpan, end) : end;
            this.timelineOffset = clamp(this.timelineOffset + (int) (delta * 4.0), 0, Math.max(0, end - span));
            return true;
        }
        return true;
    }''')

io.open(p, 'w', encoding='utf-8').write(s)
print('scroll/scrollbars/timeline panning patched')
