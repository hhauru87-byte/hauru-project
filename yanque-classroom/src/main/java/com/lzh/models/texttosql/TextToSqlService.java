package com.lzh.models.texttosql;

import com.lzh.comon.util.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.UUID;

/** 管理端数据分析用例；在远程调用前后维护可审计的数据分析运行。 */
@Service
public class TextToSqlService {
    private final TextToSqlPythonClient pythonClient;
    private final TextToSqlRunService runService;

    public TextToSqlService(TextToSqlPythonClient pythonClient, TextToSqlRunService runService) {
        this.pythonClient = pythonClient;
        this.runService = runService;
    }

    public TextToSqlModels.RouteResponse analyze(TextToSqlModels.RouteRequest request) {
        return analyze(request, "USER", UserContext.getUserId());
    }

    /** 评测任务使用同一条真实工作流，但把运行来源标记为 EVAL。 */
    public TextToSqlModels.RouteResponse analyzeForEvaluation(String question, Long userId) {
        return analyze(new TextToSqlModels.RouteRequest(question, null), "EVAL", userId);
    }

    public TextToSqlModels.RouteResponse continueAnalysis(TextToSqlOperationsModels.ContinueRequest request) {
        Map<String, Object> run = runService.byConversation(request.conversationId());
        Long runId = ((Number) run.get("id")).longValue();
        String originalQuestion = String.valueOf(run.get("original_question"));
        String finalQuestion = originalQuestion + "\n用户补充：" + request.userAnswer().trim();
        try {
            TextToSqlModels.RouteResponse response = pythonClient.continueRoute(request);
            runService.complete(runId, finalQuestion, response);
            return response;
        } catch (RuntimeException exception) {
            runService.fail(runId, safeMessage(exception));
            throw exception;
        }
    }

    private TextToSqlModels.RouteResponse analyze(
            TextToSqlModels.RouteRequest request, String sourceType, Long userId) {
        String question = request.userQuestion().trim();
        String conversationId = StringUtils.hasText(request.conversationId())
                ? request.conversationId().trim() : UUID.randomUUID().toString();
        Long runId = runService.start(conversationId, question, sourceType, userId);
        try {
            TextToSqlModels.RouteResponse response = pythonClient.route(
                    new TextToSqlModels.RouteRequest(question, conversationId));
            runService.complete(runId, question, response);
            return response;
        } catch (RuntimeException exception) {
            runService.fail(runId, safeMessage(exception));
            throw exception;
        }
    }

    private static String safeMessage(RuntimeException exception) {
        return StringUtils.hasText(exception.getMessage()) ? exception.getMessage() : "未知错误";
    }
}
