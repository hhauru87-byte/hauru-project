package com.lzh.models.aichat;

import org.junit.jupiter.api.Test;

import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 验证 Python SSE 字段可以被 Java 监听器按同一份合同解析。 */
class AiChatPythonClientSseContractTest {

    @Test
    void parsesRouteReferenceHeartbeatAndDoneEvents() {
        AiChatPythonProperties properties = new AiChatPythonProperties();
        properties.setPythonBaseUrl("http://127.0.0.1:1");
        Executor directExecutor = Runnable::run;
        AiChatPythonClient client = new AiChatPythonClient(properties, directExecutor);
        CapturingListener listener = new CapturingListener();

        client.dispatchEvent("route", "{\"mode\":\"RAG\"}", listener);
        client.dispatchEvent("reference", """
                {"knowledgeBaseId":1,"documentId":2,"documentName":"手册.md",
                 "nodeId":"node-1","chunkIndex":3,"rankNo":1,
                 "vectorScore":0.9,"rerankScore":0.8,"displayText":"请假需要审批"}
                """, listener);
        client.dispatchEvent("heartbeat", "{\"timestamp\":1}", listener);
        client.dispatchEvent("done",
                "{\"model\":\"qwen-test\",\"tokens\":12,\"mode\":\"RAG\"}", listener);
        client.dispatchEvent("error", """
                {"code":"TOOL_ERROR","message":"实时业务查询暂时不可用"}
                """, listener);

        assertEquals("RAG", listener.route);
        assertEquals("手册.md", listener.reference.getDocumentName());
        assertEquals(1, listener.heartbeats);
        assertEquals("qwen-test", listener.model);
        assertEquals(12, listener.tokens);
        assertEquals("RAG", listener.doneMode);
        assertEquals("TOOL_ERROR", listener.errorCode);
    }

    private static class CapturingListener implements AiChatPythonClient.StreamListener {
        private String route;
        private AiChatModels.ReferenceVo reference;
        private int heartbeats;
        private String model;
        private Integer tokens;
        private String doneMode;
        private String errorCode;

        @Override public void onStart(String model) { }
        @Override public void onChunk(String content) { }
        @Override public void onError(String message) { }
        @Override public void onError(String code, String message) { errorCode = code; }
        @Override public void onRoute(String mode) { this.route = mode; }
        @Override public void onReference(AiChatModels.ReferenceVo value) { reference = value; }
        @Override public void onHeartbeat() { heartbeats++; }
        @Override public void onDone(String value, Integer count, String mode) {
            model = value;
            tokens = count;
            doneMode = mode;
        }
    }
}
