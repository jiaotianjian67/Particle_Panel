# 一份计划，三个读者

编辑 start 生成的 test/workflow/版本/plan.json，保留自动生成的版本、分支、阶段和编号。以下仅展示人工字段，示例不代表实际结果。

```json
{
  "title": "改善设置面板滚动",
  "scope": ["滚动时选中项保持可见", "Keep the selection visible while scrolling"],
  "changes": [["修复滚动时选中项消失的问题", "Keep the selected row visible when scrolling"]],
  "validation": ["实测步骤、结果及局限", "Test steps, results and limitations"],
  "benchmark": true
}
```

立项先填 title 与 scope，性能任务设 benchmark 为 true。验收后填 changes 和 validation，每对中文在前、英文在后。Issue 用 scope 作验收项，PR 用 changes 和 validation 并关联 Issue，Release 用 changes 和安装信息。下载者需要知道的代价、限制和兼容性单独列入 changes。正式版另填数字 docs_pr。只改计划，预览会重新生成文案。
