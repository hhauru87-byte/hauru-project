package com.lzh.models.aichat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 验证问答运行只能从正在生成进入一个终态，终态之间不能互相覆盖。 */
class AiChatRunStateTest {

    @Test
    void processingCanFinishAsAnyTerminalState() {
        assertTrue(AiChatRunState.PROCESSING.canTransitionTo(AiChatRunState.SUCCEEDED));
        assertTrue(AiChatRunState.PROCESSING.canTransitionTo(AiChatRunState.FAILED));
        assertTrue(AiChatRunState.PROCESSING.canTransitionTo(AiChatRunState.STOPPED));
    }

    @Test
    void terminalStateCannotBeOverwrittenByLateResult() {
        assertFalse(AiChatRunState.SUCCEEDED.canTransitionTo(AiChatRunState.FAILED));
        assertFalse(AiChatRunState.FAILED.canTransitionTo(AiChatRunState.SUCCEEDED));
        assertFalse(AiChatRunState.STOPPED.canTransitionTo(AiChatRunState.SUCCEEDED));
    }
}
