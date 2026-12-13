# dev/ 说明

日常入口为 `version.ps1` 和 `workflow.py`，见[开发流程](../docs/workflow/development.md)。构建只需要项目根目录的 `src/`、`libs/`、`build.sh`。

- `patches/`：2026-12-05 ~ 2026-12-08 期间用 Python 做增量修改时留下的 `patch_*.py`。
  它们记录每一次改动的“思路/替换文本”，但：
  - 很多脚本引用的原文已经被后续改动覆盖；
  - **不要按顺序重新执行**，否则会把源码改坏；
  - 需要追溯历史时阅读即可，权威源码永远是 `src/`。
- `archive/tmp/`：早期从 `AnotherColorBlock` jar 解包出来的类/资源，用来查 ParticleEx 的
  `ParticleUtil`、表达式和粒子类型。只是参考资料，构建 classpath 用的是 `libs/particleex.jar`。

## 为什么保留

交接要求“从零无损读取项目”。保留这些文件可以让接手者看到当时的修改方式和基模组 API 线索；
如果不需要，可以整个删除 `dev/`，不会影响 `./build.sh` 与发布 jar。
