# 本地任务管理

本项目的规格和开发任务使用 `.scratch/` 下的 Markdown 文件管理。

## 目录约定

- 每个功能使用一个目录：`.scratch/<feature-slug>/`
- 功能规格：`.scratch/<feature-slug>/spec.md`
- 开发任务：`.scratch/<feature-slug>/issues/<NN>-<slug>.md`
- 每个任务单独一个文件，从 `01` 开始编号
- 不使用一个文件合并保存全部任务
- 任务文件顶部使用 `Status:` 记录分诊状态
- 讨论和补充信息追加到文件底部的 `## Comments`

## 发布任务

当技能要求“发布到任务管理器”时：

1. 创建或复用 `.scratch/<feature-slug>/`。
2. 规格写入 `spec.md`。
3. 实施任务分别写入 `issues/<NN>-<slug>.md`。

## 获取任务

当技能要求读取相关任务时，读取用户给出的任务路径或对应编号文件。

## Wayfinder 约定

- 决策地图：`.scratch/<effort>/map.md`
- 子任务：`.scratch/<effort>/issues/<NN>-<slug>.md`
- `Type:` 可取 `research`、`prototype`、`grilling`、`task`
- `Status:` 可取 `claimed`、`resolved`
- `Blocked by:` 记录阻塞任务编号
- 开始处理前将状态改为 `claimed`
- 完成后在 `## Answer` 下记录结论，并将状态改为 `resolved`
- 最后把结论摘要及文件链接追加到 `map.md`
