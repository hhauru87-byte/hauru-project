package com.lzh.models.interview;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 验证公开状态规则，防止画像、会话和复盘状态被并发请求乱跳。 */
class MockInterviewLifecycleTest {

    @Test
    void acceptsDocumentedLifecycleTransitions() {
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireProfileTransition(
                "PROFILE_PROCESSING", "PROFILE_SUCCESS"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireSessionTransition(
                "PROFILE_READY", "IN_PROGRESS"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireSessionTransition(
                "IN_PROGRESS", "FINISHED"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireReviewTransition(
                "PROCESSING", "SUCCESS"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireReviewTransition(
                "PENDING", "PROCESSING"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireReviewTransition(
                "FAILED", "PROCESSING"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireTranscriptTransition(
                "PENDING", "PROCESSING"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireTranscriptTransition(
                "PROCESSING", "POLISH_PENDING"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireTranscriptTransition(
                "POLISH_PENDING", "POLISH_PROCESSING"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireTranscriptTransition(
                "POLISH_PROCESSING", "SUCCESS"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireTranscriptTransition(
                "POLISH_PROCESSING", "FAILED"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireTranscriptTransition(
                "FAILED", "PROCESSING"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireVoiceAnswerTransition(
                "PENDING", "PROCESSING"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireVoiceAnswerTransition(
                "PROCESSING", "TRANSCRIBED"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireVoiceAnswerTransition(
                "TRANSCRIBED", "ANSWER_PROCESSING"));
        assertDoesNotThrow(() -> MockInterviewLifecycle.requireVoiceAnswerTransition(
                "ANSWER_PROCESSING", "SUCCESS"));
    }

    @Test
    void rejectsSkippingOrReopeningTerminalStates() {
        assertThrows(IllegalStateException.class, () -> MockInterviewLifecycle.requireSessionTransition(
                "PROFILE_READY", "FINISHED"));
        assertThrows(IllegalStateException.class, () -> MockInterviewLifecycle.requireSessionTransition(
                "FINISHED", "IN_PROGRESS"));
        assertThrows(IllegalStateException.class, () -> MockInterviewLifecycle.requireProfileTransition(
                "PROFILE_FAILED", "PROFILE_SUCCESS"));
        assertThrows(IllegalStateException.class, () -> MockInterviewLifecycle.requireReviewTransition(
                "SUCCESS", "PROCESSING"));
        assertThrows(IllegalStateException.class, () -> MockInterviewLifecycle.requireTranscriptTransition(
                "PENDING", "SUCCESS"));
        assertThrows(IllegalStateException.class, () -> MockInterviewLifecycle.requireVoiceAnswerTransition(
                "PENDING", "SUCCESS"));
    }
}
