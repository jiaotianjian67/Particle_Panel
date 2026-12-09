# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\CommandExport.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:220])
    s = s.replace(old, new)


rep('''            String base64 = ShowCodec.encode(copy);
            if (base64.isEmpty()) {
                return new Result(false, "导出失败：无法序列化烟花秀", lines, "", "", null);
            }
            String command = "ppanelplay " + base64;
            if (command.length() > MAX_COMMAND_LENGTH) {
                return new Result(false, "导出失败：烟花秀太大（命令 " + command.length() + " 字符），请减少镜头", lines, command, sanitize(copy.name), null);
            }

            String safe = sanitize(copy.name) + "_" + Integer.toHexString(copy.name.hashCode() & 0xFFFF);
            Path exportDir = FabricLoader.getInstance().getConfigDir()
                    .resolve("particlepanel").resolve("exports").resolve(safe);
            Files.createDirectories(exportDir);
            Files.writeString(exportDir.resolve("show.json"), ShowCodec.pretty(copy), StandardCharsets.UTF_8);
            Files.writeString(exportDir.resolve("command.txt"), command, StandardCharsets.UTF_8);
            Files.writeString(exportDir.resolve("README.txt"), instructions(safe, command.length()), StandardCharsets.UTF_8);''',
    '''            String base64 = ShowCodec.encode(copy);
            if (base64.isEmpty()) {
                return new Result(false, "导出失败：无法序列化烟花秀", lines, "", "", null);
            }
            String safe = sanitize(copy.name) + "_" + Integer.toHexString(copy.name.hashCode() & 0xFFFF);
            String functionCommand = "function particlepanel:" + safe;
            Path exportDir = FabricLoader.getInstance().getConfigDir()
                    .resolve("particlepanel").resolve("exports").resolve(safe);
            Files.createDirectories(exportDir);
            byte[] datapack = buildDatapack(base64, safe);
            Path datapackFile = exportDir.resolve(safe + "_datapack.zip");
            Files.write(datapackFile, datapack);
            Files.writeString(exportDir.resolve("show.json"), ShowCodec.pretty(copy), StandardCharsets.UTF_8);
            Files.writeString(exportDir.resolve("command.txt"), "/" + functionCommand, StandardCharsets.UTF_8);
            Files.writeString(exportDir.resolve("README.txt"), instructions(safe, functionCommand.length()), StandardCharsets.UTF_8);''')

rep('''            byte[] data = format == Format.LITEMATIC ? buildLitematic(command, safe) : buildStructure(command);''',
    '''            byte[] data = format == Format.LITEMATIC ? buildLitematic(functionCommand, safe) : buildStructure(functionCommand);''')

rep('''            lines.add("命令长度：" + command.length() + " 字符");
            try {
                client.keyboardHandler.setClipboard("/" + command);
                lines.add("已复制召唤指令到剪贴板：/ppanelplay …");
            } catch (RuntimeException e) {
                lines.add("复制到剪贴板失败：" + e.getMessage());
            }''',
    '''            lines.add("召唤指令：/" + functionCommand);
            try {
                client.keyboardHandler.setClipboard("/" + functionCommand);
                lines.add("已复制短指令到剪贴板（可直接粘贴执行）");
            } catch (RuntimeException e) {
                lines.add("复制到剪贴板失败：" + e.getMessage());
            }
            Path worldPack = null;
            MinecraftServer server = client.getSingleplayerServer();
            if (server != null) {
                try {
                    Path datapacks = server.getWorldPath(LevelResource.ROOT).resolve("datapacks");
                    Files.createDirectories(datapacks);
                    worldPack = datapacks.resolve("particlepanel_" + safe + ".zip");
                    Files.write(worldPack, datapack);
                    lines.add("数据包已写入存档：/reload 后生效");
                } catch (IOException e) {
                    lines.add("写入存档数据包失败：" + e.getMessage());
                }
            }
            lines.add("数据包：" + datapackFile);''')

rep('''            Path worldFile = null;
            MinecraftServer server = client.getSingleplayerServer();
            if (format == Format.LITEMATIC) {''',
    '''            Path worldFile = worldPack;
            if (format == Format.LITEMATIC) {''')

rep('''            return new Result(true, "已导出 " + safe + "（" + copy.shots.size() + " 发）", lines, command, safe, configFile);''',
    '''            return new Result(true, "已导出 " + safe + "（" + copy.shots.size() + " 发）", lines, functionCommand, safe, configFile);''')

# keep imports: ZipOutputStream
rep('''import java.util.zip.GZIPOutputStream;''', '''import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;''')

# add buildDatapack before buildStructure
rep('''    /** Builds a 1x2x2 structure with a command block, one button and a support block. */''',
    '''    /** Builds a datapack containing one function that runs /ppanelplay with the whole show. */
    public static byte[] buildDatapack(String base64, String safe) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(buffer)) {
            zip.putNextEntry(new ZipEntry("pack.mcmeta"));
            String meta = "{\\"pack\\":{\\"pack_format\\":" + SharedConstants.DATA_PACK_FORMAT_MAJOR
                    + ",\\"description\\":\\"ParticlePanel " + safe + "\\"}}";
            zip.write(meta.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("data/particlepanel/function/" + safe + ".mcfunction"));
            zip.write(("ppanelplay " + base64).getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return buffer.toByteArray();
    }

    /** Builds a 1x2x2 structure with a command block, one button and a support block. */''')

io.open(p, 'w', encoding='utf-8').write(s)
print('datapack export patched')
