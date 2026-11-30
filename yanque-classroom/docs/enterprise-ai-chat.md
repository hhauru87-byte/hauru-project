# 企业级 AI 问答：启动、验证与排障

当前项目仍按单实例运行，不拆微服务。“企业级”主要体现在状态、幂等、并发、
限流、上下文、缓存和恢复边界清晰。

## 一、启动顺序

先确认 Redis 6379、MySQL 和 Milvus 19530 可访问。

Java 后端，在 D:\projects\LL_xianxia 执行：

    mvn spring-boot:run

Python AI 服务，在 D:\py_projects\PythonProject 执行：

    uv run uvicorn yanque_ai.main:app --app-dir Src --host 127.0.0.1 --port 8001 --reload

也可以使用统一入口 `uv run python main.py`；根目录早期示例 `app.py` 已移除。

学生端，在 D:\projects\LL_xianxia\student-frontend 执行：

    npm run dev

## 二、一次提问经历什么

1. 学生端每次点击发送生成新的 requestId。
2. Java 校验登录学生、会话归属、分钟限流和每日额度。
3. MySQL 先保存用户问题和 PROCESSING 问答运行。
4. 同一会话通过 Redis 锁保证同一时刻只生成一个回答。
5. Python 路由为 DIRECT、RAG、TOOL 或 RAG_TOOL。
6. Java 通过 SSE 转发路径、引用、内容、心跳、完成或错误事件。
7. 完整回答保存成功后，运行变为 SUCCEEDED；失败和停止不会进入后续上下文。

刷新页面时以前端查询到的 MySQL 运行状态为准，不依赖浏览器内存。

## 三、历史上下文

- 只查询拥有完整用户消息和助手消息的 SUCCEEDED 运行。
- 最近 5 轮成功问答保留原文。
- 更早内容约达到 4,000 token 时，在 Java 本地生成结构化摘要。
- 摘要保存在 ai_chat_session_summary，通过版本号避免并发覆盖。
- 失败、停止和正在生成的内容不会影响下一次回答。

经用户明确授权，Java 只将本地压缩后的旧摘要作为背景数据随当前问题发送给百炼；
被压缩掉的逐条原始消息不再发送。最近 5 轮完整问答仍会参与上下文。

## 四、DIRECT 语义缓存

只有同时满足以下条件才会使用语义缓存：

- 最终路径是 DIRECT，且问答运行已经在 Java 成功落库；
- 本轮没有历史上下文；
- 缓存属于同一学生、同一模型、同一提示词编码和版本；
- 余弦相似度不低于 0.95，缓存生成时间不超过 24 小时。

缓存使用独立 Milvus Collection yanque_ai_direct_cache。RAG、工具、组合、
失败和停止回答永不写入。Milvus 或 Embedding 失败时直接调用模型，不影响问答。

可在 Python .env 中按需覆盖：

    AI_SEMANTIC_CACHE_ENABLED=true
    AI_SEMANTIC_CACHE_COLLECTION=yanque_ai_direct_cache
    AI_SEMANTIC_CACHE_THRESHOLD=0.95
    AI_SEMANTIC_CACHE_TTL_SECONDS=86400

## 五、超时和恢复

- SSE 超时会写入 TIMEOUT，学生看到“AI回答超时，请重新生成”。
- 启动时将旧进程遗留的 PROCESSING 运行标记为失败并释放锁。
- 运行期间每分钟扫描一次；超过 240 秒仍在生成的运行自动标记为 TIMEOUT。
- Redis 锁释放使用 requestId 比较删除，不会误删后来请求获得的新锁。

超时秒数可通过 AI_CHAT_PROCESSING_TIMEOUT_SECONDS 调整。

## 六、验证命令

Java 全量测试：

    mvn test

Python 离线测试：

    $env:PYTHONPATH='Src'
    uv run python -m unittest discover -s test -p '*_test.py' -v

学生端：

    npm run test:sse-contract
    npm run build

显式真实百炼冒烟测试会读取 .env，但不会打印密钥：

    $env:PYTHONPATH='Src'
    uv run python test/bailian_api_test.py

## 七、常见故障

- 缓存服务不可用：检查 Redis 是否启动、端口是否为 6379。
- AI 服务连接失败：确认 Python 正式服务运行在 127.0.0.1:8001。
- RAG 没有结果：检查文档是否 INDEXED、Milvus 是否启动、向量维度是否一致。
- 相似问题没有命中：确认是无历史 DIRECT 问答、同一学生和同一提示词版本。
- 一直显示正在生成：等待定时恢复，或重启 Java 清理遗留运行。
- 前端直接出现完整回答：语义缓存命中会立即返回；未命中才是模型原生流。

日志可使用 requestId 和 guid 定位同一次问答。学生端只展示友好错误；
Python 堆栈、内部地址和配置内容只写服务端日志。
