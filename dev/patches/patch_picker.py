# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\ui\FireworkScreen.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:200])
    s = s.replace(old, new)


# export choice: shrink path box, add browse button
rep('''        Ui.text(g, this.font, "导出目录", x + 8, y + 32, Ui.TEXT_DIM);
        drawValueBox(g, x + 44, y + 30, w - 52, 12, "EXPORT_DIR",
                this.exportPathInput.isBlank() ? "默认 config/particlepanel/exports" : this.exportPathInput, 0);
        hot("e:EXPORT_DIR", x + 44, y + 30, w - 52, 12);''',
    '''        Ui.text(g, this.font, "导出目录", x + 8, y + 32, Ui.TEXT_DIM);
        drawValueBox(g, x + 44, y + 30, w - 96, 12, "EXPORT_DIR",
                this.exportPathInput.isBlank() ? "默认 config/particlepanel/exports" : this.exportPathInput, 0);
        hot("e:EXPORT_DIR", x + 44, y + 30, w - 96, 12);
        Ui.button(g, this.font, x + w - 48, y + 30, 40, 12, "浏览…", hover(x + w - 48, y + 30, 40, 12), true);
        hot("exp:pickdir", x + w - 48, y + 30, 40, 12);''')

# load dialog path row: add browse
rep('''        Ui.text(g, this.font, "路径", x + 6, iy + 2, Ui.TEXT_DIM);
        drawValueBox(g, x + 30, iy, w - 78, 12, "IMPORT_PATH", this.importPathInput, 0);
        hot("e:IMPORT_PATH", x + 30, iy, w - 78, 12);
        Ui.button(g, this.font, x + w - 44, iy, 38, 12, "导入", hover(x + w - 44, iy, 38, 12), true);
        hot("dlg:import", x + w - 44, iy, 38, 12);''',
    '''        Ui.text(g, this.font, "路径", x + 6, iy + 2, Ui.TEXT_DIM);
        drawValueBox(g, x + 30, iy, w - 116, 12, "IMPORT_PATH", this.importPathInput, 0);
        hot("e:IMPORT_PATH", x + 30, iy, w - 116, 12);
        Ui.button(g, this.font, x + w - 82, iy, 32, 12, "浏览", hover(x + w - 82, iy, 32, 12), true);
        hot("dlg:pickfile", x + w - 82, iy, 32, 12);
        Ui.button(g, this.font, x + w - 46, iy, 40, 12, "导入", hover(x + w - 46, iy, 40, 12), true);
        hot("dlg:import", x + w - 46, iy, 40, 12);''')

# actions for pickers
rep('''            case "exp:cancel" -> this.exportChoiceOpen = false;''',
    '''            case "exp:cancel" -> this.exportChoiceOpen = false;
            case "exp:pickdir" -> {
                String chosen = choosePath(true);
                if (chosen != null) {
                    this.exportPathInput = chosen;
                    status("导出目录：" + chosen);
                }
            }
            case "dlg:pickfile" -> {
                String chosen = choosePath(false);
                if (chosen != null) {
                    this.importPathInput = chosen;
                    status("方案文件：" + chosen);
                }
            }''')

# helper before showExportResult
rep('''    private void showExportResult(CommandExport.Result result) {''',
    '''    /** Native-ish Swing directory/file picker (AWT dialogs are not available for GLFW windows). */
    private String choosePath(boolean directory) {
        try {
            final String[] result = {null};
            javax.swing.SwingUtilities.invokeAndWait(() -> {
                javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
                chooser.setDialogTitle(directory ? "选择导出目录" : "选择烟花秀方案 JSON");
                chooser.setFileSelectionMode(directory
                        ? javax.swing.JFileChooser.DIRECTORIES_ONLY : javax.swing.JFileChooser.FILES_ONLY);
                chooser.setCurrentDirectory(Minecraft.getInstance().gameDirectory);
                if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION
                        && chooser.getSelectedFile() != null) {
                    result[0] = chooser.getSelectedFile().getAbsolutePath();
                }
            });
            return result[0];
        } catch (Throwable t) {
            status("无法打开文件选择器：" + t.getMessage());
            return null;
        }
    }

    private void showExportResult(CommandExport.Result result) {''')

io.open(p, 'w', encoding='utf-8').write(s)
print('file pickers added')
