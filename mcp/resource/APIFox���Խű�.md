## APIFox 测试

公共配置：

```text
请求方式：POST
请求地址：http://127.0.0.1:8092/mcp
```

Headers：

| Header | Value |
| --- | --- |
| Content-Type | application/json |
| Accept | application/json, text/event-stream |

初始化请求 Body：

```json
{
  "jsonrpc": "2.0",
  "id": 0,
  "method": "initialize",
  "params": {
    "protocolVersion": "2025-06-18",
    "capabilities": {},
    "clientInfo": {
      "name": "apifox-python-day01",
      "version": "0.1"
    }
  }
}
```

复制响应头中的 `Mcp-Session-Id`，后续请求都带上这个 Header。

查看工具列表 Body：

```json
{
  "jsonrpc": "2.0",
  "id": 1,
  "method": "tools/list",
  "params": {}
}
```

调用 `hello` Body：

```json
{
  "jsonrpc": "2.0",
  "id": 2,
  "method": "tools/call",
  "params": {
    "name": "hello",
    "arguments": {
      "name": "张三"
    }
  }
}
```