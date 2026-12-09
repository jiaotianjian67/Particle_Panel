// SPDX-License-Identifier: GPL-3.0-only
// Copyright (c) 2026 ParticlePanel Contributors
package com.particlepanel.panel;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Exports a show as a ready-to-place command-block structure.
 *
 * <p>The structure contains a command block with {@code /ppanelplay <base64 show>} plus a
 * stone button. Pressing the button makes the server broadcast the show to every client that
 * has ParticlePanel, so the exact same particles are replayed in the world.</p>
 */
public final class CommandExport {
    private static final int MAX_COMMAND_LENGTH = 32000;

    private CommandExport() {
    }

    public enum Format {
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

    public static Result export(Show source, Minecraft client, Format format) {
        return export(source, client, format, null);
    }

    public static Result export(Show source, Minecraft client, Format format, String customPath) {
        List<String> lines = new ArrayList<>();
        try {
            Show copy = source.copy();
            copy.clampValues();
            for (Shot shot : copy.shots) {
                // The control panel is placed on the ground; lift bursts into the sky.
                shot.offY += 18.0;
            }
            String base64 = ShowCodec.encode(copy);
            if (base64.isEmpty()) {
                return new Result(false, "导出失败：无法序列化烟花秀", lines, "", "", null);
            }
            String safe = sanitize(copy.name) + "_" + Integer.toHexString(copy.name.hashCode() & 0xFFFF);
            String functionCommand = "function particlepanel:" + safe;
            Path exportRoot = FabricLoader.getInstance().getConfigDir()
                    .resolve("particlepanel").resolve("exports");
            if (customPath != null && !customPath.isBlank()) {
                try {
                    Path custom = Path.of(customPath.trim());
                    if (!custom.isAbsolute()) {
                        custom = client.gameDirectory.toPath().resolve(custom);
                    }
                    exportRoot = custom;
                } catch (RuntimeException ignored) {
                    // Fall back to the default directory.
                }
            }
            Path exportDir = exportRoot.resolve(safe);
            Files.createDirectories(exportDir);
            byte[] datapack = buildDatapack(base64, safe);
            Path datapackFile = exportDir.resolve(safe + "_datapack.zip");
            Files.write(datapackFile, datapack);
            Files.writeString(exportDir.resolve("show.json"), ShowCodec.pretty(copy), StandardCharsets.UTF_8);
            Files.writeString(exportDir.resolve("command.txt"), "/" + functionCommand, StandardCharsets.UTF_8);
            Files.writeString(exportDir.resolve("README.txt"), instructions(safe, functionCommand.length()), StandardCharsets.UTF_8);
            String extension = format == Format.LITEMATIC ? ".litematic" : ".nbt";
            byte[] data = format == Format.LITEMATIC ? buildLitematic(functionCommand, safe) : buildStructure(functionCommand);
            Path configFile = exportDir.resolve(safe + extension);
            Files.write(configFile, data);
            lines.add("格式：" + format.label);
            lines.add("配置目录：" + exportDir);
            lines.add("召唤指令：/" + functionCommand);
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
            lines.add("数据包：" + datapackFile);

            Path worldFile = worldPack;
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
            return new Result(true, "已导出 " + safe + "（" + copy.shots.size() + " 发）", lines, functionCommand, safe, configFile);
        } catch (IOException | RuntimeException e) {
            return new Result(false, "导出失败：" + e.getMessage(), lines, "", "", null);
        }
    }

    private static String instructions(String safe, int commandLength) {
        return """
                ParticlePanel 烟花秀命令方块导出
                ================================
                结构名：%s
                命令长度：%d 字符
                ================================

                使用方法：
                1. 把本目录下的 %s.nbt 放进存档的
                   generated/minecraft/structure/ 目录（单人游戏会自动写入）。
                2. 在游戏里用结构方块加载它，或者执行：
                   /place template minecraft:%s
                3. 结构放下后会出现一个按钮和命令方块，按下按钮即可播放整场烟花。
                4. 服务器需要安装 ParticlePanel + ParticleEx；客户端需要安装 ParticlePanel + ParticleEx。

                说明：
                - 命令方块执行 /ppanelplay <数据>，服务器会把整场烟花广播给所有装模组的玩家。
                - 粒子由客户端生成，所以每个装模组的玩家都能看到完整效果。
                - 结构可放在任意位置，烟花会以命令方块所在位置为原点播放。
                """.formatted(safe, commandLength, safe, safe);
    }

    /** Builds a datapack containing one function that runs /ppanelplay with the whole show. */
    public static byte[] buildDatapack(String base64, String safe) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(buffer)) {
            zip.putNextEntry(new ZipEntry("pack.mcmeta"));
            String meta = "{\"pack\":{\"pack_format\":" + SharedConstants.DATA_PACK_FORMAT_MAJOR
                    + ",\"description\":\"ParticlePanel " + safe + "\"}}";
            zip.write(meta.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("data/particlepanel/function/" + safe + ".mcfunction"));
            zip.write(("ppanelplay " + base64).getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return buffer.toByteArray();
    }

    /** Builds a 1x2x2 structure with a command block, one button and a support block. */
    public static byte[] buildStructure(String command) throws IOException {
        int dataVersion = SharedConstants.WORLD_VERSION;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(buffer)) {
            // root compound
            out.writeByte(10);
            writeName(out, "");
            writeInt(out, "DataVersion", dataVersion);
            writeIntList(out, "size", new int[]{1, 2, 2});

            // palette
            out.writeByte(9);
            writeName(out, "palette");
            out.writeByte(10);
            out.writeInt(3);
            // stone
            writeString(out, "Name", "minecraft:stone");
            out.writeByte(0);
            // command block
            writeString(out, "Name", "minecraft:command_block");
            out.writeByte(10);
            writeName(out, "Properties");
            writeString(out, "facing", "north");
            writeString(out, "conditional", "false");
            out.writeByte(0);
            out.writeByte(0);
            // stone button (wall mounted on the command block's south face)
            writeString(out, "Name", "minecraft:stone_button");
            out.writeByte(10);
            writeName(out, "Properties");
            writeString(out, "face", "wall");
            writeString(out, "facing", "south");
            writeString(out, "powered", "false");
            out.writeByte(0);
            out.writeByte(0);

            // blocks
            out.writeByte(9);
            writeName(out, "blocks");
            out.writeByte(10);
            out.writeInt(3);
            // base stone
            writeIntList(out, "pos", new int[]{0, 0, 0});
            writeInt(out, "state", 0);
            out.writeByte(0);
            // command block with block entity
            writeIntList(out, "pos", new int[]{0, 1, 0});
            writeInt(out, "state", 1);
            out.writeByte(10);
            writeName(out, "nbt");
            writeString(out, "id", "minecraft:command_block");
            writeString(out, "Command", command);
            writeByte(out, "auto", 0);
            writeByte(out, "conditionMet", 0);
            writeByte(out, "powered", 0);
            writeByte(out, "TrackOutput", 0);
            writeByte(out, "UpdateLastExecution", 1);
            writeLong(out, "LastExecution", 0L);
            writeInt(out, "SuccessCount", 0);
            out.writeByte(0);
            out.writeByte(0);
            // button
            writeIntList(out, "pos", new int[]{0, 1, 1});
            writeInt(out, "state", 2);
            out.writeByte(0);

            // end root
            out.writeByte(0);
        }
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(compressed)) {
            gzip.write(buffer.toByteArray());
        }
        return compressed.toByteArray();
    }

    /** Builds a Litematica v6 schematic with the same button + command block. */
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

    private static void writeName(DataOutputStream out, String name) throws IOException {
        byte[] bytes = name.getBytes(StandardCharsets.UTF_8);
        out.writeShort(bytes.length);
        out.write(bytes);
    }

    private static void writeString(DataOutputStream out, String name, String value) throws IOException {
        out.writeByte(8);
        writeName(out, name);
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.writeShort(bytes.length);
        out.write(bytes);
    }

    private static void writeByte(DataOutputStream out, String name, int value) throws IOException {
        out.writeByte(1);
        writeName(out, name);
        out.writeByte(value);
    }

    private static void writeInt(DataOutputStream out, String name, int value) throws IOException {
        out.writeByte(3);
        writeName(out, name);
        out.writeInt(value);
    }

    private static void writeLong(DataOutputStream out, String name, long value) throws IOException {
        out.writeByte(4);
        writeName(out, name);
        out.writeLong(value);
    }

    private static void writeIntList(DataOutputStream out, String name, int[] values) throws IOException {
        out.writeByte(9);
        writeName(out, name);
        out.writeByte(3);
        out.writeInt(values.length);
        for (int value : values) {
            out.writeInt(value);
        }
    }

    public static String sanitize(String name) {
        String cleaned = name == null ? "" : name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_");
        cleaned = cleaned.replaceAll("_+", "_").replaceAll("^_|_$", "");
        if (cleaned.isBlank()) {
            cleaned = "show";
        }
        return cleaned.length() > 24 ? cleaned.substring(0, 24) : cleaned;
    }
}
