# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:200])
    s = s.replace(old, new)


# extra fields for lane packing
rep('''    private int timelineTrackW;
    private double timelineScale;''', '''    private int timelineTrackW;
    private int[] timelineLanes = new int[0];
    private int timelineLaneHeight = 12;
    private double timelineScale;''')

# replace clip drawing with lane packing
old_clips = '''        int clipY = trackY + 10;
        int clipH = Math.max(14, trackH - 14);
        for (int i = 0; i < this.show.shots.size(); i++) {
            Shot shot = this.show.shots.get(i);
            FireworkPreset preset = shot.preset();
            int color = preset == null ? 0xFFFFFF : preset.color1;
            int cx = trackX + (int) (shot.time * this.timelineScale);
            int cw = Math.max(6, (int) (shot.effectiveDuration() * this.timelineScale));
            boolean selected = i == this.selectedShot;
            int fill = 0xFF000000 | darken(color, 0.42);
            Ui.frame(g, cx, clipY, cw, clipH, fill, selected ? 0xFFFFFFFF : 0xFF3A4560);
            if (selected) {
                g.fill(cx, clipY, cx + cw, clipY + 2, Ui.ACCENT2);
            }
            if (cw > 34) {
                String label = Ui.fmt(shot.time / 20.0, 1) + "s " + preset.zh;
                Ui.text(g, this.font, Ui.fit(this.font, label, cw - 4), cx + 2, clipY + 4, 0xFFF2F5FF);
            }
            g.fill(cx + cw - 2, clipY, cx + cw, clipY + clipH, selected ? 0xFFFFFFFF : 0x66FFFFFF);
        }'''
new_clips = '''        computeTimelineLanes();
        int laneCount = 1;
        for (int lane : this.timelineLanes) {
            laneCount = Math.max(laneCount, lane + 1);
        }
        int lanesTop = trackY + 9;
        int lanesH = Math.max(8, trackH - 9);
        int laneH = Math.max(4, lanesH / Math.max(1, laneCount));
        this.timelineLaneHeight = laneH;
        int clipH = Math.max(4, laneH - 2);
        for (int i = 0; i < this.show.shots.size(); i++) {
            Shot shot = this.show.shots.get(i);
            FireworkPreset preset = shot.preset();
            int color = preset == null ? 0xFFFFFF : preset.color1;
            int cx = trackX + (int) (shot.time * this.timelineScale);
            int cw = Math.max(6, (int) (shot.effectiveDuration() * this.timelineScale));
            int lane = i < this.timelineLanes.length ? this.timelineLanes[i] : 0;
            int clipY = lanesTop + lane * laneH;
            boolean selected = i == this.selectedShot;
            int fill = 0xFF000000 | darken(color, 0.42);
            Ui.frame(g, cx, clipY, cw, clipH, fill, selected ? 0xFFFFFFFF : 0xFF3A4560);
            if (selected) {
                g.fill(cx, clipY, cx + cw, clipY + 1, Ui.ACCENT2);
            }
            if (cw > 40 && clipH >= 9) {
                String label = Ui.fmt(shot.time / 20.0, 1) + "s " + preset.zh;
                Ui.text(g, this.font, Ui.fit(this.font, label, cw - 4), cx + 2, clipY + (clipH - this.font.lineHeight) / 2, 0xFFF2F5FF);
            }
            g.fill(cx + cw - 2, clipY, cx + cw, clipY + clipH, selected ? 0xFFFFFFFF : 0x66FFFFFF);
        }'''
rep(old_clips, new_clips)

# clipAt using lanes
old_clipat = '''    private int clipAt(double mx, double my) {
        for (int i = this.show.shots.size() - 1; i >= 0; i--) {
            Shot shot = this.show.shots.get(i);
            int cx = this.timelineTrackX + (int) (shot.time * this.timelineScale);
            int cw = Math.max(6, (int) (shot.effectiveDuration() * this.timelineScale));
            int clipY = this.timelineTrackY + 10;
            int clipH = Math.max(14, this.timelineH - 24 - 14);
            if (mx >= cx - 1 && mx < cx + cw + 1 && my >= clipY && my < clipY + clipH) {
                return i;
            }
        }
        return -1;
    }'''
new_clipat = '''    private void computeTimelineLanes() {
        int n = this.show.shots.size();
        this.timelineLanes = new int[n];
        int[] laneEnd = new int[64];
        for (int i = 0; i < n; i++) {
            Shot shot = this.show.shots.get(i);
            int end = shot.time + Math.max(10, shot.effectiveDuration());
            int lane = 0;
            while (lane < laneEnd.length && laneEnd[lane] > shot.time) {
                lane++;
            }
            if (lane >= laneEnd.length) {
                lane = laneEnd.length - 1;
            }
            this.timelineLanes[i] = lane;
            laneEnd[lane] = end;
        }
    }

    private int clipAt(double mx, double my) {
        int laneCount = 1;
        for (int lane : this.timelineLanes) {
            laneCount = Math.max(laneCount, lane + 1);
        }
        int trackY = this.timelineTrackY;
        int trackH = this.timelineH - 24;
        int lanesTop = trackY + 9;
        int lanesH = Math.max(8, trackH - 9);
        int laneH = Math.max(4, lanesH / Math.max(1, laneCount));
        for (int i = this.show.shots.size() - 1; i >= 0; i--) {
            Shot shot = this.show.shots.get(i);
            int cx = this.timelineTrackX + (int) (shot.time * this.timelineScale);
            int cw = Math.max(6, (int) (shot.effectiveDuration() * this.timelineScale));
            int lane = i < this.timelineLanes.length ? this.timelineLanes[i] : 0;
            int clipY = lanesTop + lane * laneH;
            int clipH = Math.max(4, laneH - 2);
            if (mx >= cx - 1 && mx < cx + cw + 1 && my >= clipY - 1 && my < clipY + clipH + 1) {
                return i;
            }
        }
        return -1;
    }'''
rep(old_clipat, new_clipat)

# dev scroll helper
rep('''    /** Development helper: add a preset by id (bypasses the category scroll). */''',
    '''    /** Development helper: scroll the shot editor. */
    public void devScrollEditor(int delta) {
        this.editorScroll = clamp(this.editorScroll + delta, 0, this.editorMaxScroll);
    }

    /** Development helper: add a preset by id (bypasses the category scroll). */''')

io.open(p, 'w', encoding='utf-8').write(s)
print('timeline lanes + devScrollEditor applied')
