# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()
if 'devEditorScroll' not in s:
    s = s.replace('''    /** Development helper: scroll the shot editor. */''',
                  '''    public int devEditorScroll() {
        return this.editorScroll;
    }

    /** Development helper: scroll the shot editor. */''')
    io.open(p, 'w', encoding='utf-8').write(s)
    print('getter added')

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()
old = """                    case 2 -> {
                        screen.devScrollEditor(200);
                        yield true;
                    }"""
new = """                    case 2 -> {
                        int before = screen.devEditorScroll();
                        screen.mouseScrolled(300, 300, 0, -3);
                        log("fw wheel editor " + before + " -> " + screen.devEditorScroll());
                        screen.devScrollEditor(200);
                        yield true;
                    }"""
if old not in s:
    raise SystemExit('step 2 not found')
s = s.replace(old, new)
io.open(p, 'w', encoding='utf-8').write(s)
print('wheel test added')
