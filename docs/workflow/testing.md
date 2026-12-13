# 验证与安装

- build 在临时目录运行 ./build.sh，核对 JAR 元数据。check 每次构建，源码、产物、脚本及所检查的依赖和选项一致才复用 both 与 viewport。环境变化、最终复核或怀疑缓存时用 check -Refresh。要求 fw validate 634/634、两项完成标记、无 AUTOTEST FAIL。专项另测。
- check -Install 通过后同步到 `E:\.minecraft\versions\PWT&TACS\mods`。install 可单独安装已验证包。先暂存校验，再将旧包移入实例 backups，失败回滚，最后核对唯一 JAR 与 SHA256。用 grill-me 询问实测结果。
- 性能任务先 check，再运行 `./dev/version.ps1 bench -Baseline 1.8.1-beta.1`（示例，替换为实际前版，两个包都须在 dist）。独立测试副本使用 test-pack 配置，固定编辑器、45 发、种子 734993、1920×1080、关垂直同步。光影开关各三轮，交替先后。-Rounds 1 仅冒烟。核对同一光影包、镜头和参数，记录 results.json 的峰值、dense44k、FPS、p95、CPU/GPU。未达到目标密度时不得外推。bench-pass 只表示采样完成，性能结论须另审。
- test/workflow 下优先看 tests.json、bench-时间/results.json，失败查对应日志。完整数据按[基准](../optimization/benchmarks.md)口径整理。

1.9.x 另按[多人验收](../testing/multiplayer.md)测试。每版更新[进度](../roadmap/1.9.x.md)，区分实际与模拟结果。
