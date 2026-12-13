# 导出/复刻细节（容易踩坑）

> 迁自 1.8.1-beta.1 交接资料，保留历史章节号。旧路径、测试数据与手动命令仅供排障。日常操作见[开发流程](../workflow/development.md)。

## 8. 导出/复刻细节（容易踩坑）

### 8.1 数据包函数（1.5 起）

- `buildDatapack(base64, safe)`：
  - `pack.mcmeta`：`{"pack":{"pack_format": SharedConstants.DATA_PACK_FORMAT_MAJOR, ...}}`
  - `data/particlepanel/function/<safe>.mcfunction`：一行 `ppanelplay <base64>`
  - 注意 26.1 数据包目录是 **`function` 单数**、`advancement` 单数。
- 结构内命令方块执行 `function particlepanel:<safe>`（短指令），不再塞 600+ 字符。
- 剪贴板复制 `/function particlepanel:<safe>`，聊天栏可直接执行（长度约 32 字符，不再受 256 字符限制）。
- 单机导出后需要 **`/reload`** 才能让新数据包函数生效（导出结果对话框会提示）。
- 多人：把 `_datapack.zip` 放到服务器的 `world/datapacks/`，`/reload` / `/datapack enable`。

### 8.2 原版结构 NBT

- 写 `generated/minecraft/structure/<safe>.nbt`（**structure 单数**，不是 structures）。
- 结构是 1×2×2：底座 + 命令方块 + 按钮；按钮朝向由原版结构方块格式决定。
- 列表元素编码不需要 type/name 头（曾在这里踩坑导致加载失败）。
- 放置：`/place template minecraft:<safe>` 或结构方块。

### 8.3 Litematica

- v6 布局：`Metadata`、`Regions/CommandPanel`、`palette`（air/stone/command_block/stone_button）、`BlockStates`（紧凑位打包）、`TileEntities`。
- 文件写到 `schematics/<safe>.litematic`。
- **未在真实 Litematica 里加载验证**（测试环境没有装 Litematica）；NBT 字段/结构做过解析校验，但不同 Litematica 版本可能要求不同 `Version`/`SubVersion`。优先用原版 `.nbt` 验证。

### 8.4 服务端/客户端要求

- 服务端：ParticlePanel + ParticleEx；`/ppanelplay` 需要权限等级 2（命令方块可执行）。
- 客户端：ParticlePanel + ParticleEx；纯原版客户端看不到粒子。
- 结构放在任意位置，烟花以命令方块位置为原点。

---
