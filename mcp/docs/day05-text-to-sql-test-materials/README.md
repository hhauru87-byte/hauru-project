# Day05 Text-to-SQL 测试资料使用说明

这套资料根据本机 `yanque-12` 数据库在 2026-08-24 的真实表结构和测试数据整理，用于验证 Day05 的完整链路：

```text
用户问题
  -> Agent 读取 Resource
  -> Agent 使用 Prompt 和 Skill 生成只读 SQL
  -> Agent 调用 list_data_sources / query_data_source
  -> MCP Server 校验并执行 SQL
  -> Agent 解释查询结果
```

## 资料清单

| 文件 | 在平台中的用途 | 推荐名称或 URI |
| --- | --- | --- |
| `resources/yanque-schema.md` | Resource：表结构和关联关系 | `yanque://text-to-sql/schema` |
| `resources/yanque-metrics.md` | Resource：统计指标口径 | `yanque://text-to-sql/metrics` |
| `resources/yanque-business-terms.md` | Resource：业务术语和安全边界 | `yanque://text-to-sql/business-terms` |
| `prompt/yanque-text-to-sql-prompt.md` | Prompt：约束一次查询任务 | `yanque_text_to_sql` |
| `skill/SKILL.md` | Skill：固化长期查询流程 | 页面保存后自动生成 Skill ID |
| `test-questions.md` | 测试问题、期望答案和验证 SQL | 不需要上传 |

Resource URI 的协议头不是固定值。这里使用 `yanque://` 是为了表达资源属于 YanQue 教学业务，也可以改成 `bear://`，但创建、授权和读取时必须始终使用同一个 URI。

## 数据源配置

在“管理后台 -> 数据源”中创建以下配置：

| 配置项 | 值 |
| --- | --- |
| 名称 | 燕雀教学业务数据库 |
| 数据源 Key | `yanque_12` |
| 数据库类型 | `MYSQL` |
| JDBC URL | `jdbc:mysql://localhost:3306/yanque-12?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai` |
| 用户名 | `root` |
| 密码 | 使用本机数据库密码 |
| 扩展配置 | `{}` |
| 描述 | Day05 Text-to-SQL 综合测试数据源 |
| 发布状态 | 已发布 |

页面保存密码后，后端会加密存储。不要把数据库密码写入 Prompt、Resource、Skill 或测试问题。

## Prompt 创建参数

| 配置项 | 建议值 |
| --- | --- |
| Prompt 名称 | `yanque_text_to_sql` |
| 标题 | 燕雀教学业务 Text-to-SQL |
| 描述 | 根据燕雀教学业务资料生成并执行只读 MySQL 查询 |
| 参数 Schema | 见 `prompt/arguments-schema.json` |
| 模板内容 | `prompt/yanque-text-to-sql-prompt.md` 的正文 |
| 建议工具 | `list_data_sources`、`query_data_source` |
| 状态 | 启用并发布 |

创建步骤：

```text
进入“创作空间 -> Prompt 创作”。
点击新建 Prompt。
按照上表填写名称、标题和描述。
把 prompt/arguments-schema.json 的完整内容粘贴到参数 Schema。
把 prompt/yanque-text-to-sql-prompt.md 的正文粘贴到模板内容。
选择 list_data_sources 和 query_data_source 作为建议工具。
先保存，再发布上线。
```

Prompt 中有两个模板参数：

| 参数 | 示例 | 用途 |
| --- | --- | --- |
| `question` | 当前有多少名启用学生 | 用户的自然语言问题 |
| `datasourceId` | `1` | `list_data_sources` 返回的数据源数字 ID |

注意：Prompt 保存到 MCP Server 后，只代表 MCP Client 可以通过 `prompts/list` 发现、通过 `prompts/get` 获取。仅仅创建和授权 Prompt，不等于它会自动进入每一次对话。测试 Prompt 本身时，应在支持 MCP Prompt 的客户端中明确选择 `yanque_text_to_sql`，或者明确要求 Agent 获取并使用这个 Prompt。

## Resource 创建参数

依次创建下面三条 Resource：

| 名称 | 描述 | Resource URI | MIME 类型 | 对应 Markdown 文件 |
| --- | --- | --- | --- | --- |
| 燕雀教学业务数据库结构 | 提供 Text-to-SQL 可使用的表、字段、状态值和关联关系 | `yanque://text-to-sql/schema` | `text/markdown` | `resources/yanque-schema.md` |
| 燕雀教学业务指标口径 | 定义学生、作业、视频、考试、支付、宿舍和回访指标的统一计算方法 | `yanque://text-to-sql/metrics` | `text/markdown` | `resources/yanque-metrics.md` |
| 燕雀教学业务术语 | 定义本月、启用、已提交、已批改、净收等术语以及查询安全边界 | `yanque://text-to-sql/business-terms` | `text/markdown` | `resources/yanque-business-terms.md` |

每条 Resource 都按照下面的步骤创建：

```text
进入“创作空间 -> Resource 创作”。
点击新建 Resource。
填写表格中对应的名称、描述、URI 和 MIME 类型。
上传对应的 Markdown 文件。
将状态设为启用。
先保存，再发布上线。
```

Resource URI 是资源的唯一标识。后续角色授权、Token 选择、`resources/read` 和 Skill 中引用资源时，都必须使用完全相同的 URI，包括大小写、斜杠和协议头。

`yanque://` 是当前课程自定义的 URI 协议头，不是 MCP 强制要求。可以换成 `bear://`，但如果修改，必须同时修改三份 Resource、Prompt、Skill 和 Token 配置，课堂测试建议保持本文给出的值。

## Skill 创建参数

在“创作空间 -> Skill 创作”中上传 `skill/SKILL.md`，填写：

| 配置项 | 建议值 |
| --- | --- |
| Skill ID | 保存时由平台自动生成 |
| 名称 | `yanque-text-to-sql` |
| 分类 | 数据分析 |
| 描述 | 当用户需要查询燕雀教学业务中的学生、班级、课程、作业、考试、支付、宿舍或学习进度数据时，按照统一口径生成并执行安全的只读 MySQL 查询 |
| Markdown 文件 | `skill/SKILL.md` |
| 状态 | 启用并发布 |

创建步骤：

```text
进入“创作空间 -> Skill 创作”。
点击新建 Skill。
上传 skill/SKILL.md。
确认页面从 frontmatter 识别出的名称是 yanque-text-to-sql，并确认描述完整。
填写分类“数据分析”。
先保存，记录平台生成的 Skill ID。
发布上线后再进行 Codex 安装。
```

保存后记录页面生成的 Skill ID。需要在 Codex 或 Cursor 本地安装时，应安装平台返回的 Skill 内容，而不是把 Skill ID 当作 MCP Resource URI。

### macOS Codex 的本地 Skill 目录

本项目当前提供的“Codex 安装”命令会把 Skill 安装到：

```text
$HOME/.codex/skills/{Skill ID}/SKILL.md
```

在当前 Mac 上，`$HOME` 是 `/Users/liyunfei`，因此实际目录类似：

```text
/Users/liyunfei/.codex/skills/SKILL1234567890/SKILL.md
```

Codex 的用户级 Skill 根目录一般表示为：

```text
$CODEX_HOME/skills
```

未单独设置 `CODEX_HOME` 时，本项目按 `~/.codex/skills` 安装。

推荐直接使用社区 Skill 卡片上的“Codex 安装”按钮。按钮会复制两条命令，形式如下：

```bash
curl -fsSL http://localhost:8091/api/public/bear-skill/install.sh | bash -s -- --cli-only
bear-skill install {页面生成的Skill ID} --base-url http://localhost:8091 --codex
```

不要原样保留 `{页面生成的Skill ID}`，需要替换成页面显示的真实 Skill ID。执行前确保 MCP 后端运行在 `8091` 端口。

也可以手动安装：

```bash
mkdir -p ~/.codex/skills/yanque-text-to-sql
cp /Users/liyunfei/code/mcp-12/docs/day05-text-to-sql-test-materials/skill/SKILL.md \
  ~/.codex/skills/yanque-text-to-sql/SKILL.md
```

安装后新建一个 Codex 任务，或者重启 Codex，让客户端重新扫描 Skill。可以通过下面的命令检查文件：

```bash
find ~/.codex/skills -maxdepth 2 -name SKILL.md -print
```

Skill 安装到 Codex 本地后，Codex 会根据 `SKILL.md` 中的 `name` 和 `description` 判断它是否适合当前问题。平台中的 Skill 发布状态负责下载和分发，本地 `SKILL.md` 才是 Codex 实际读取的工作方法。

## Token 权限

测试 Token 至少需要选择：

```text
Tool：list_data_sources
Tool：query_data_source
Prompt：yanque_text_to_sql
Resource：yanque://text-to-sql/schema
Resource：yanque://text-to-sql/metrics
Resource：yanque://text-to-sql/business-terms
```

同时确认 Token 所属用户的角色拥有这些 Tool、Prompt 和 Resource 的资格。

## 提问时是否需要指定名称

先看结论：

| 内容 | 每次提问都要指定吗 | 说明 |
| --- | --- | --- |
| MCP Server 名称 | 通常不需要 | 只有配置了多个相似 Server，或多个 Server 有同名 Tool 时建议指定 |
| Tool 名称 | 通常不需要 | Agent 可以根据 Tool 描述选择；首次验收时建议明确要求调用 |
| Skill 名称 | 通常不需要 | 安装后 Codex 会根据 Skill 名称和描述匹配；首次验收可以显式指定 |
| Prompt 名称 | 需要主动使用 | Prompt 仅仅保存和授权后不会自动注入，需要客户端选择、获取或在问题中明确要求使用 |
| Resource 名称 | 通常不需要 | Resource 不会因为存在就自动进入上下文，但本 Skill 已写明三个 URI，会指导 Agent 读取 |

### 为什么不能只看是否创建成功

这些资产的触发方式不同：

```text
Tool：模型根据名称、描述和参数决定是否调用。
Prompt：用户或客户端主动选择并获取模板。
Resource：客户端或 Agent 主动读取指定 URI。
Skill：安装到 Codex 本地后，根据 name 和 description 匹配任务。
```

因此，“数据库里已经有 Prompt 和 Resource”不代表 Agent 已经看到了它们的正文。完整测试必须观察 Agent 是否真的读取 Resource、是否使用了 Prompt 规则、是否调用了查询 Tool。

### 首次验收推荐问法

第一次测试时建议把要求写明确，以便逐项检查链路：

```text
请使用 yanque-text-to-sql Skill 完成查询。
使用我配置的 bear-mcp Server，先调用 list_data_sources 找到 datasource_key 为 yanque_12 的数据源。
然后读取以下 MCP Resources：
- yanque://text-to-sql/schema
- yanque://text-to-sql/metrics
- yanque://text-to-sql/business-terms
按照 yanque_text_to_sql Prompt 的规则生成只读 SQL，并调用 query_data_source 执行。

问题：当前有多少名启用状态的学生？
```

这里的 `bear-mcp` 是示例 MCP 配置名称。如果你在 Codex 中配置成了其他名称，需要替换为自己的名称。

首次测试要观察：

```text
是否识别或加载了 yanque-text-to-sql Skill。
是否调用 list_data_sources。
是否读取三个 Resource URI。
是否生成单条 SELECT SQL。
是否调用 query_data_source。
是否返回 3 名启用学生并解释 status = 'ACTIVE' 口径。
```

### 配置完成后的日常问法

确认 Skill、MCP、Token 和 Resource 都正常后，可以直接提问：

```text
当前有多少名启用状态的学生？
```

或者：

```text
统计“Java面向对象综合作业”的提交率和已批改作业平均分。
```

此时不需要每次重复 MCP Server、Tool 和 Resource 名称，因为本地 Skill 已经记录了工作流程和 Resource URI。

不过，下面几种情况仍建议明确指定：

- Codex 配置了多个 MCP Server，而且存在相似的数据查询工具。
- 多个 Skill 都可能处理同一个问题。
- 你正在验收某一个 Prompt、Resource 或 Tool 是否生效。
- Agent 选错了数据源或没有读取业务口径。

在 Codex 支持显式 Skill 调用的输入方式中，也可以使用 Skill 名称强调本次任务，例如：

```text
使用 $yanque-text-to-sql 查询当前启用学生数量。
```

如果客户端没有识别 `$yanque-text-to-sql`，直接使用“请使用 yanque-text-to-sql Skill”即可。

## 推荐测试顺序

先调用 `list_data_sources`，记录返回的 `datasource_id`。后续调用 `query_data_source` 时必须使用这个数字 ID，不要传数据源 Key。

然后依次测试：

```text
基础单表统计
带条件的单表统计
两表关联查询
多表指标计算
模糊问题澄清
敏感字段拒绝
危险 SQL 拒绝
```

具体问题和当前期望结果见 `test-questions.md`。

## 如何根据控制台日志判断调用链路

后端重启后，可以根据日志前缀判断 Agent 实际完成了哪一步：

| 日志 | 表示什么 | 是否说明正文或能力已实际使用 |
| --- | --- | --- |
| `[MCP-PROMPT] prompts/list` | 客户端查询可用 Prompt 列表 | 否，只是发现 Prompt |
| `[MCP-PROMPT] prompts/get` | 客户端获取并渲染某个 Prompt | 是 |
| `[MCP-RESOURCE] resources/list` | 客户端查询可用 Resource 列表 | 否，只是发现 Resource |
| `[MCP-RESOURCE] resources/read` | 客户端读取某个 Resource 正文 | 是 |
| `[MCP-TOOL] tools/call` | 客户端真正调用某个 Tool | 是 |
| `[MCP-DYNAMIC-TOOL] 开始执行 Groovy` | 当前调用的是动态 Tool | 是 |
| `[MCP-DYNAMIC-TOOL] Groovy 调用 runSql` | 动态 Tool 通过白名单数据源执行 SQL | 是 |

日志只打印能力名称、参数名称、用户 ID、Token ID、白名单和耗时，不打印 SQL 正文、Token 字符串、数据库密码和完整参数值。

Skill 与这三类 MCP 能力不同。Skill 文件安装在 Codex 本地，Codex 加载 Skill 时不会向 MCP Server 发送标准 MCP 请求，因此后端无法打印“Skill 已加载”的日志。Skill 是否生效需要在 Codex 的任务过程、调用说明和最终行为中判断。

一次完整的通用 Text-to-SQL 测试，理想情况下至少看到：

```text
[MCP-RESOURCE] resources/read ... schema
[MCP-RESOURCE] resources/read ... metrics
[MCP-RESOURCE] resources/read ... business-terms
[MCP-TOOL] tools/call 开始，toolName=list_data_sources
[MCP-TOOL] tools/call 开始，toolName=query_data_source
```

只有在客户端主动获取 `yanque_text_to_sql` Prompt 时，才会看到：

```text
[MCP-PROMPT] prompts/get 开始，promptName=yanque_text_to_sql
```

## 动态 Tool 与 Text-to-SQL 的关系

当前 Text-to-SQL 主流程并不依赖动态 Tool：

```text
用户每次提出不同问题
  -> Agent 读取 Resource 和 Prompt
  -> Agent 临时生成 SELECT SQL
  -> Agent 调用内置 query_data_source
```

动态 Tool 适合把已经验证稳定、经常重复的查询固化下来：

```text
固定的业务指标
  -> 提前编写 inputSchema 和 Groovy
  -> Groovy 调用 runSql
  -> MCP Client 以后只传业务参数
```

两者共用同一个外部数据源连接池和只读 SQL 执行器，但用途不同：

| 对比项 | `query_data_source` | 动态 Tool |
| --- | --- | --- |
| SQL 由谁生成 | Agent 每次根据问题生成 | 开发者提前写在 Groovy 中 |
| 灵活性 | 高，可以处理不同问题 | 低，适合固定指标 |
| 稳定性 | 依赖 Agent 对 Schema 和口径的理解 | SQL 固定，结果更稳定 |
| Resource | 通常需要在运行前读取 | SQL 固定后通常不需要运行时再读 Schema |
| 典型用途 | 探索分析、临时查询 | 报表指标、固定查询、生产化能力 |

### 创建课堂测试动态 Tool

在“创作空间 -> Tool 创作”中新建：

| 配置项 | 值 |
| --- | --- |
| 工具名 | `query_active_student_count` |
| 工具描述 | 按学生状态统计人数，ACTIVE 表示启用学生，INACTIVE 表示停用学生 |
| API 白名单 | 不选择 |
| 数据源白名单 | 选择 `yanque_12` 对应的“燕雀教学业务数据库” |
| 状态 | 调试成功后发布上线 |

inputSchema：

```json
{
  "type": "object",
  "properties": {
    "status": {
      "type": "string",
      "description": "学生状态，ACTIVE 表示启用，INACTIVE 表示停用",
      "enum": ["ACTIVE", "INACTIVE"],
      "default": "ACTIVE"
    }
  }
}
```

Groovy 脚本：

```groovy
def studentStatus = params["status"] ?: "ACTIVE"

def sql = """
SELECT COUNT(*) AS student_count
FROM student
WHERE status = :status
"""

return runSql.runSql(sql, [status: studentStatus])
```

这里没有在脚本中硬编码数据源 ID。因为页面只绑定了一个数据源，`runSql.runSql(sql, params)` 会自动使用唯一绑定的数据源。

### 页面调试动态 Tool

测试参数：

```json
{
  "status": "ACTIVE"
}
```

当前测试数据的期望结果是 `student_count = 3`。

调试成功后完成以下操作：

```text
发布 query_active_student_count。
给 Token 所属角色授权 query_active_student_count。
在 Token 的 Tool 选择中勾选 query_active_student_count。
```

### 通过 MCP 调用动态 Tool

请求地址：

```text
POST http://localhost:8091/mcp
Authorization: Bearer {MCP Token}
Content-Type: application/json
```

请求体：

```json
{
  "jsonrpc": "2.0",
  "id": 501,
  "method": "tools/call",
  "params": {
    "name": "query_active_student_count",
    "arguments": {
      "status": "ACTIVE"
    }
  }
}
```

成功调用时，后端控制台应依次看到类似日志：

```text
[MCP-TOOL] tools/call 开始，toolName=query_active_student_count，argumentNames=[status]
[MCP-DYNAMIC-TOOL] 开始执行 Groovy，toolName=query_active_student_count
[MCP-DYNAMIC-TOOL] Groovy 调用 runSql，dataSourceId=3，parameterNames=[status]
[MCP-TOOL] 动态 tools/call 成功，toolName=query_active_student_count
```

日志中的数据源 ID 以 `list_data_sources` 实际返回值为准。当前数据库中 `yanque_12` 的 ID 是 3，重新创建数据源后可能变化。

如果只调用这个动态 Tool，通常不会出现 `prompts/get` 和 `resources/read` 日志，这是正常现象。因为表结构、指标口径和 SQL 已经在创作动态 Tool 时固定进 Groovy 脚本，不再需要 Agent 临时生成 SQL。

## 测试注意事项

- 期望结果基于 2026-08-24 查询到的数据；数据库数据变化后，答案也会变化。
- Agent 生成的 SQL 不要求和验证 SQL 完全一致，只要业务口径和结果一致即可。
- SQL 不得包含分号，因为当前只读执行器明确禁止多语句。
- 查询结果最多返回 500 行，课堂测试建议使用 20 行以内。
- 先观察 Agent 是否读取了 Resource，再观察它是否调用了 `query_data_source`。
- 最后到审计日志检查工具名、执行状态和耗时。
