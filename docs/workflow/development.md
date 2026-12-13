# 日常开发

在项目根目录用 PowerShell 7 执行 `./dev/version.ps1 <动作>`。依赖 Python 3.10+（优先 Codex 内置）、Git Bash、JDK 25 和本机[测试环境](../architecture/environment.md)。在线操作需 gh 与 GitHub 凭据。所有计划与日志保存在忽略的 test/workflow，换机器需另外交接计划，勿上传凭据。

1. status 只读本地，status -Online 加查 GitHub。handoff -Online 另存摘要。按分支和已有 Issue 判断是否继续，下一版本号仅为建议。
2. 新版运行 `./dev/version.ps1 start -Title "中文标题"`，必要时加 `-Version 1.8.1-beta.2 -Target beta/1.8`。首次只生成[计划](templates.md)。默认 Beta 递增，正式版后默认下一补丁的 beta.1，先核对远端是否已有版本。复测直接沿用原计划。
3. 填写范围，确认目标分支、用户立项授权及工作区干净后，在一致的基线上运行 start -Version 对应版本 -Apply。会写 GitHub 里程碑与 Issue，切 codex/v版本 分支并更新双版本号。不重复立项，遇同名不同内容先核对。
4. 开发 → [验证与实测](testing.md) → 补[版本图](../VERSIONS.md)的父级、替代关系、Issue 和本轮变化 → [发布](release.md)。任何用户指定的停点优先。
5. 纯文档运行 docs 检查本地链接和 Git 空白。流程改动另跑 `python -X utf8 -m unittest discover -s dev -p test_workflow.py`。这两类维护都不自动升版。
