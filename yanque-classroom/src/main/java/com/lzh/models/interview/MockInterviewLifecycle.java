package com.lzh.models.interview;

import java.util.Map;
import java.util.Set;

/**
 * 模拟面试的公开状态规则。
 *
 * <p>业务服务在执行数据库 CAS 更新前先调用这里，避免画像、会话或复盘越过必要阶段。</p>
 */
public final class MockInterviewLifecycle {

    private static final Map<String, Set<String>> PROFILE_TRANSITIONS = Map.of(
            "PROFILE_PROCESSING", Set.of("PROFILE_SUCCESS", "PROFILE_FAILED"));
    private static final Map<String, Set<String>> SESSION_TRANSITIONS = Map.of(
            "PROFILE_READY", Set.of("IN_PROGRESS"),
            "IN_PROGRESS", Set.of("FINISHED"));
    private static final Map<String, Set<String>> TRANSCRIPT_TRANSITIONS = Map.of(
            "PENDING", Set.of("PROCESSING"),
            "PROCESSING", Set.of("POLISH_PENDING", "FAILED"),
            "POLISH_PENDING", Set.of("POLISH_PROCESSING"),
            "POLISH_PROCESSING", Set.of("SUCCESS", "FAILED"),
            "FAILED", Set.of("PROCESSING"));
    private static final Map<String, Set<String>> REVIEW_TRANSITIONS = Map.of(
            "PENDING", Set.of("PROCESSING"),
            "PROCESSING", Set.of("SUCCESS", "FAILED"),
            "FAILED", Set.of("PROCESSING"));
    private static final Map<String, Set<String>> VOICE_ANSWER_TRANSITIONS = Map.of(
            "PENDING", Set.of("PROCESSING"),
            "PROCESSING", Set.of("TRANSCRIBED", "FAILED"),
            "TRANSCRIBED", Set.of("ANSWER_PROCESSING"),
            "ANSWER_PROCESSING", Set.of("SUCCESS", "FAILED"),
            "FAILED", Set.of("PROCESSING"));

    private MockInterviewLifecycle() {
    }

    public static void requireProfileTransition(String current, String next) {
        requireTransition("候选人画像", PROFILE_TRANSITIONS, current, next);
    }

    public static void requireSessionTransition(String current, String next) {
        requireTransition("模拟面试会话", SESSION_TRANSITIONS, current, next);
    }

    public static void requireReviewTransition(String current, String next) {
        requireTransition("面试复盘", REVIEW_TRANSITIONS, current, next);
    }

    public static void requireTranscriptTransition(String current, String next) {
        requireTransition("录音转写", TRANSCRIPT_TRANSITIONS, current, next);
    }

    public static void requireVoiceAnswerTransition(String current, String next) {
        requireTransition("语音回答", VOICE_ANSWER_TRANSITIONS, current, next);
    }

    private static void requireTransition(String lifecycle, Map<String, Set<String>> transitions,
            String current, String next) {
        if (!transitions.getOrDefault(current, Set.of()).contains(next)) {
            throw new IllegalStateException(lifecycle + "状态不能从 " + current + " 变为 " + next);
        }
    }
}
