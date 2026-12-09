# -*- coding: utf-8 -*-
import io

# ---------------- ShowStore stash ----------------
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\ShowStore.java'
s = io.open(p, encoding='utf-8').read()
if 'stashPath' not in s:
    anchor = '''    public static Show load(String name) {'''
    method = '''    /** A quick "temporary save" slot, separate from the named show list. */
    public static boolean stash(Show show) {
        if (show == null) {
            return false;
        }
        ensureDir();
        try {
            Files.writeString(stashPath(), GSON.toJson(show), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static Show loadStash() {
        Path path = stashPath();
        if (!Files.exists(path)) {
            return null;
        }
        try {
            Show show = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), Show.class);
            if (show != null) {
                show.clampValues();
            }
            return show;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public static Path stashPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("particlepanel").resolve("stash.json");
    }

'''
    if anchor not in s:
        raise SystemExit('ShowStore anchor missing')
    s = s.replace(anchor, method + anchor)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('stash added')

# ---------------- ShowRunner auto stash on finish ----------------
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\ShowRunner.java'
s = io.open(p, encoding='utf-8').read()
if 'stashed' not in s:
    s = s.replace('''    private static boolean playing;''', '''    private static boolean playing;
    private static boolean stashed;''')
    s = s.replace('''        fired = new boolean[copy.shots.size()];
        PENDING.clear();
        ROCKETS.clear();''', '''        fired = new boolean[copy.shots.size()];
        PENDING.clear();
        ROCKETS.clear();
        stashed = false;''')
    s = s.replace('''        age++;
        int duration = show.durationTicks();
        if (age > duration) {''', '''        age++;
        int duration = show.durationTicks();
        if (!show.loop && !stashed && age > duration + 1) {
            stashed = true;
            ShowStore.stash(show);
        }
        if (age > duration) {''')
    io.open(p, 'w', encoding='utf-8').write(s)
    print('auto stash added')

# ---------------- FireworkScreen: duration label + stash UI ----------------
p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()

old_label = '''                String label = Ui.fmt(shot.time / 20.0, 1) + "s " + preset.zh;'''
new_label = '''                String label = "时长 " + Ui.fmt(shot.effectiveDuration() / 20.0, 1) + "s " + preset.zh;'''
if old_label not in s:
    raise SystemExit('timeline label missing')
s = s.replace(old_label, new_label)

old_header = '''        int dupX = x + 50;
        Ui.button(g, this.font, dupX, y + 1, 28, 11, "复制", hover(dupX, y + 1, 28, 11), selectedShot() != null);
        Ui.button(g, this.font, dupX + 30, y + 1, 28, 11, "删除", hover(dupX + 30, y + 1, 28, 11), selectedShot() != null);
        if (selectedShot() != null) {
            hot("shot:dup", dupX, y + 1, 28, 11);
            hot("shot:del", dupX + 30, y + 1, 28, 11);
        }'''
new_header = '''        int dupX = x + 44;
        Ui.button(g, this.font, dupX, y + 1, 24, 11, "复制", hover(dupX, y + 1, 24, 11), selectedShot() != null);
        Ui.button(g, this.font, dupX + 26, y + 1, 24, 11, "删除", hover(dupX + 26, y + 1, 24, 11), selectedShot() != null);
        if (selectedShot() != null) {
            hot("shot:dup", dupX, y + 1, 24, 11);
            hot("shot:del", dupX + 26, y + 1, 24, 11);
        }
        int stashX = dupX + 56;
        Ui.button(g, this.font, stashX, y + 1, 30, 11, "预览", hover(stashX, y + 1, 30, 11), true);
        Ui.button(g, this.font, stashX + 32, y + 1, 30, 11, "暂存", hover(stashX + 32, y + 1, 30, 11), true);
        Ui.button(g, this.font, stashX + 64, y + 1, 30, 11, "恢复", hover(stashX + 64, y + 1, 30, 11),
                ShowStore.loadStash() != null);
        hot("act:previewshow", stashX, y + 1, 30, 11);
        hot("act:stash", stashX + 32, y + 1, 30, 11);
        hot("act:stashload", stashX + 64, y + 1, 30, 11);'''
if old_header not in s:
    raise SystemExit('timeline header missing')
s = s.replace(old_header, new_header)

# actions
s = s.replace('''            case "play" -> {''', '''            case "previewshow" -> {
                if (client.level == null || client.player == null) {
                    status("请先进入世界");
                    return;
                }
                ShowRunner.play(this.show, client);
                status("预览整场");
            }
            case "stash" -> {
                this.show.clampValues();
                boolean ok = ShowStore.stash(this.show);
                status(ok ? "已暂存（预览结束也会自动暂存）" : "暂存失败");
            }
            case "stashload" -> {
                Show stashed = ShowStore.loadStash();
                if (stashed != null) {
                    this.show = stashed;
                    this.selectedShot = 0;
                    this.editorScroll = 0;
                    status("已恢复暂存");
                } else {
                    status("没有可恢复的暂存");
                }
            }
            case "play" -> {''')
io.open(p, 'w', encoding='utf-8').write(s)
print('timeline label + stash UI added')
