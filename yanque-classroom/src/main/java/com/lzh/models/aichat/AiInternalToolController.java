package com.lzh.models.aichat;

import com.lzh.comon.apires.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

/**
 * 仅供 Python AI 服务调用的内部工具接口。
 *
 * <p>该路径不走管理员 Token 和请求签名，但每次请求都必须通过独立的 X-Internal-Token 校验。</p>
 */
@RestController
@RequestMapping("/internal/ai/tools")
public class AiInternalToolController {

    private final AiInternalToolService toolService;

    public AiInternalToolController(AiInternalToolService toolService) {
        this.toolService = toolService;
    }

    /** 返回指定学生某一天的实时课表，供 get_student_day_schedule 工具使用。 */
    @GetMapping("/student-day-schedule")
    public ApiResponse<Map<String, Object>> studentDaySchedule(
            @RequestHeader("X-Internal-Token") String internalToken,
            @RequestParam Long studentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        toolService.verifyInternalToken(internalToken);
        return ApiResponse.success(toolService.studentDaySchedule(studentId, date));
    }
}
