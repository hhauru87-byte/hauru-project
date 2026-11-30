# 分诊标签

工程技能使用五种标准分诊角色。本项目在本地任务文件的 `Status:` 字段中直接使用对应名称。

| 标准角色 | 本项目状态 | 含义 |
| --- | --- | --- |
| `needs-triage` | `needs-triage` | 等待维护者判断和分类 |
| `needs-info` | `needs-info` | 缺少信息，等待报告者补充 |
| `ready-for-agent` | `ready-for-agent` | 信息完整，可以交给 Agent 实施 |
| `ready-for-human` | `ready-for-human` | 需要人工处理 |
| `wontfix` | `wontfix` | 确认不实施 |

技能提到某个分诊角色时，使用表中对应的状态名称。
