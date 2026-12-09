# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\panel\CommandExport.java'
s = io.open(p, encoding='utf-8').read()


def rep(old, new):
    global s
    if old not in s:
        raise SystemExit('MISSING:\n' + old[:200])
    s = s.replace(old, new)


rep('''    public record Result(boolean ok, String message, List<String> lines, String command, String name, Path nbtPath) {
    }

    public static Result export(Show source, Minecraft client) {''',
    '''    public enum Format {
        VANILLA("原版结构 .nbt"),
        LITEMATIC("Litematica .litematic");

        public final String label;

        Format(String label) {
            this.label = label;
        }
    }

    public record Result(boolean ok, String message, List<String> lines, String command, String name, Path nbtPath) {
    }

    public static Result export(Show source, Minecraft client) {
        return export(source, client, Format.VANILLA);
    }

    public static Result export(Show source, Minecraft client, Format format) {''')

rep('''            Files.writeString(exportDir.resolve("README.txt"), instructions(safe, command.length()), StandardCharsets.UTF_8);
            byte[] structure = buildStructure(command);
            Path configNbt = exportDir.resolve(safe + ".nbt");
            Files.write(configNbt, structure);
            lines.add("配置目录：" + exportDir);
            lines.add("命令长度：" + command.length() + " 字符");

            Path worldNbt = null;
            MinecraftServer server = client.getSingleplayerServer();
            if (server != null) {
                try {
                    Path generated = server.getWorldPath(LevelResource.ROOT).resolve("generated").resolve("minecraft").resolve("structure");
                    Files.createDirectories(generated);
                    worldNbt = generated.resolve(safe + ".nbt");
                    Files.write(worldNbt, structure);
                    try {
                        server.getStructureManager().onResourceManagerReload(server.getResourceManager());
                    } catch (RuntimeException ignored) {
                        // The structure block reads the file directly as a fallback.
                    }
                    lines.add("已写入存档结构：/place template minecraft:" + safe);
                } catch (IOException e) {
                    lines.add("写入存档结构失败：" + e.getMessage());
                }
            } else {
                lines.add("联机时请把 " + safe + ".nbt 放到存档的");
                lines.add("generated/minecraft/structure/ 下");
            }

            lines.add("放下结构后按按钮即可复刻整场烟花");
            lines.add("客户端需安装 ParticlePanel + ParticleEx");
            lines.add("服务器需安装 ParticlePanel（提供 /ppanelplay）");
            lines.add("结构文件：" + configNbt);
            if (worldNbt != null) {
                lines.add("存档内：" + worldNbt);
            }
            return new Result(true, "已导出 " + safe + "（" + copy.shots.size() + " 发）", lines, command, safe, configNbt);''',
    '''            Files.writeString(exportDir.resolve("README.txt"), instructions(safe, command.length()), StandardCharsets.UTF_8);
            String extension = format == Format.LITEMATIC ? ".litematic" : ".nbt";
            byte[] data = format == Format.LITEMATIC ? buildLitematic(command, safe) : buildStructure(command);
            Path configFile = exportDir.resolve(safe + extension);
            Files.write(configFile, data);
            lines.add("格式：" + format.label);
            lines.add("配置目录：" + exportDir);
            lines.add("命令长度：" + command.length() + " 字符");
            try {
                client.keyboardHandler.setClipboard("/" + command);
                lines.add("已复制召唤指令到剪贴板：/ppanelplay …");
            } catch (RuntimeException e) {
                lines.add("复制到剪贴板失败：" + e.getMessage());
            }

            Path worldFile = null;
            MinecraftServer server = client.getSingleplayerServer();
            if (format == Format.LITEMATIC) {
                try {
                    Path schematics = client.gameDirectory.toPath().resolve("schematics");
                    Files.createDirectories(schematics);
                    worldFile = schematics.resolve(safe + extension);
                    Files.write(worldFile, data);
                    lines.add("已写入投影目录：schematics/" + safe + extension);
                } catch (IOException e) {
                    lines.add("写入 schematics 失败：" + e.getMessage());
                }
            } else if (server != null) {
                try {
                    Path generated = server.getWorldPath(LevelResource.ROOT).resolve("generated").resolve("minecraft").resolve("structure");
                    Files.createDirectories(generated);
                    worldFile = generated.resolve(safe + extension);
                    Files.write(worldFile, data);
                    try {
                        server.getStructureManager().onResourceManagerReload(server.getResourceManager());
                    } catch (RuntimeException ignored) {
                        // The structure block reads the file directly as a fallback.
                    }
                    lines.add("已写入存档结构：/place template minecraft:" + safe);
                } catch (IOException e) {
                    lines.add("写入存档结构失败：" + e.getMessage());
                }
            } else {
                lines.add("联机时请把 " + safe + extension + " 放到存档/投影目录");
            }

            lines.add("放下结构后按按钮即可复刻整场烟花");
            lines.add("客户端需安装 ParticlePanel + ParticleEx");
            lines.add("服务器需安装 ParticlePanel（提供 /ppanelplay）");
            lines.add("结构文件：" + configFile);
            if (worldFile != null) {
                lines.add("输出：" + worldFile);
            }
            return new Result(true, "已导出 " + safe + "（" + copy.shots.size() + " 发）", lines, command, safe, configFile);''')

# append litematic builder before writeName helper
rep('''    private static void writeName(DataOutputStream out, String name) throws IOException {''',
    '''    /** Builds a Litematica v6 schematic with the same button + command block. */
    public static byte[] buildLitematic(String command, String name) throws IOException {
        int dataVersion = SharedConstants.WORLD_VERSION;
        long now = System.currentTimeMillis();
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(buffer)) {
            out.writeByte(10);
            writeName(out, "");
            writeInt(out, "MinecraftDataVersion", dataVersion);
            writeInt(out, "Version", 6);
            writeInt(out, "SubVersion", 1);

            // Metadata
            writeCompoundStart(out, "Metadata");
            writeString(out, "Name", name);
            writeString(out, "Author", "ParticlePanel");
            writeString(out, "Description", "ParticlePanel 烟花秀命令方块控制台");
            writeInt(out, "RegionCount", 1);
            writeInt(out, "TotalVolume", 4);
            writeInt(out, "TotalBlocks", 3);
            writeLong(out, "TimeCreated", now);
            writeLong(out, "TimeModified", now);
            writeInt(out, "SchematicVersion", 6);
            writeInt(out, "MinecraftDataVersion", dataVersion);
            writeCompoundStart(out, "EnclosingSize");
            writeInt(out, "x", 1);
            writeInt(out, "y", 2);
            writeInt(out, "z", 2);
            out.writeByte(0);
            out.writeByte(0);

            // Regions
            writeCompoundStart(out, "Regions");
            writeCompoundStart(out, "CommandPanel");
            writeCompoundStart(out, "Position");
            writeInt(out, "x", 0);
            writeInt(out, "y", 0);
            writeInt(out, "z", 0);
            out.writeByte(0);
            writeCompoundStart(out, "Size");
            writeInt(out, "x", 1);
            writeInt(out, "y", 2);
            writeInt(out, "z", 2);
            out.writeByte(0);

            // BlockStatePalette: air, stone, command block, button
            out.writeByte(9);
            writeName(out, "BlockStatePalette");
            out.writeByte(10);
            out.writeInt(4);
            writePaletteEntry(out, "minecraft:air", null, null);
            writePaletteEntry(out, "minecraft:stone", null, null);
            writePaletteEntry(out, "minecraft:command_block", new String[]{"facing", "conditional"}, new String[]{"north", "false"});
            writePaletteEntry(out, "minecraft:stone_button", new String[]{"face", "facing", "powered"}, new String[]{"wall", "south", "false"});

            // BlockStates: index = x + z*sizeX + y*sizeX*sizeZ, 2 bits per entry
            long packed = 1L | (0L << 2) | (2L << 4) | (3L << 6);
            out.writeByte(12);
            writeName(out, "BlockStates");
            out.writeInt(1);
            out.writeLong(packed);

            // TileEntities
            out.writeByte(9);
            writeName(out, "TileEntities");
            out.writeByte(10);
            out.writeInt(1);
            writeString(out, "id", "minecraft:command_block");
            writeString(out, "Command", command);
            writeInt(out, "x", 0);
            writeInt(out, "y", 1);
            writeInt(out, "z", 0);
            writeByte(out, "auto", 0);
            writeByte(out, "conditionMet", 0);
            writeByte(out, "powered", 0);
            writeByte(out, "TrackOutput", 0);
            writeByte(out, "UpdateLastExecution", 1);
            writeLong(out, "LastExecution", 0L);
            writeInt(out, "SuccessCount", 0);
            out.writeByte(0);

            writeEmptyList(out, "Entities");
            writeEmptyList(out, "PendingBlockTicks");
            writeEmptyList(out, "PendingFluidTicks");
            out.writeByte(0); // end region
            out.writeByte(0); // end Regions
            out.writeByte(0); // end root
        }
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(compressed)) {
            gzip.write(buffer.toByteArray());
        }
        return compressed.toByteArray();
    }

    private static void writePaletteEntry(DataOutputStream out, String name, String[] keys, String[] values) throws IOException {
        writeString(out, "Name", name);
        if (keys != null && values != null && keys.length > 0) {
            writeCompoundStart(out, "Properties");
            for (int i = 0; i < keys.length; i++) {
                writeString(out, keys[i], values[i]);
            }
            out.writeByte(0);
        }
        out.writeByte(0);
    }

    private static void writeCompoundStart(DataOutputStream out, String name) throws IOException {
        out.writeByte(10);
        writeName(out, name);
    }

    private static void writeEmptyList(DataOutputStream out, String name) throws IOException {
        out.writeByte(9);
        writeName(out, name);
        out.writeByte(10);
        out.writeInt(0);
    }

    private static void writeName(DataOutputStream out, String name) throws IOException {''')

io.open(p, 'w', encoding='utf-8').write(s)
print('litematic export added')
