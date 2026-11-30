package com.lzh.models.exam.service;

import com.lzh.comon.exception.BusinessException;
import com.lzh.models.exam.mapper.ExamMapper;
import com.lzh.models.exam.pojo.ExamModels;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 试卷分值必须是整值，但允许使用 5.0、10.0 这类 BigDecimal 表示。 */
class ExamScoreValidationTest {

    private ExamMapper mapper;
    private ExamService service;

    @BeforeEach
    void setUp() {
        mapper = mock(ExamMapper.class);
        service = new ExamService(mapper);
        when(mapper.selectCourseStages(1L)).thenReturn(List.of("基础阶段"));
        when(mapper.selectQuestion(10L)).thenReturn(Map.of("id", 10L, "status", "ENABLED"));
        when(mapper.selectQuestionCourses(10L)).thenReturn(
                List.of(Map.of("courseId", 1L, "stageName", "基础阶段")));
        when(mapper.insertPaper(anyMap())).thenAnswer(invocation -> {
            invocation.<Map<String, Object>>getArgument(0).put("id", 99L);
            return 1;
        });
    }

    @Test
    void rejectsFractionalQuestionScore() {
        ExamModels.PaperSaveReq request = paper(new BigDecimal("5.5"));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createPaper(request));

        assertEquals("试卷总分和每道题分值必须是整数，例如 5.0、10.0", exception.getMessage());
        verify(mapper, never()).insertPaper(anyMap());
    }

    @Test
    void acceptsWholeNumberDecimalScore() {
        ExamModels.PaperSaveReq request = paper(new BigDecimal("5.0"));

        Long paperId = service.createPaper(request);

        assertEquals(99L, paperId);
        verify(mapper).insertPaperQuestion(99L, 10L, new BigDecimal("5.0"));
    }

    private ExamModels.PaperSaveReq paper(BigDecimal score) {
        ExamModels.PaperQuestionReq question = new ExamModels.PaperQuestionReq();
        question.setQuestionId(10L);
        question.setQuestionScore(score);
        ExamModels.PaperSaveReq request = new ExamModels.PaperSaveReq();
        request.setPaperName("整数分值试卷");
        request.setCourseId(1L);
        request.setStageName("基础阶段");
        request.setTotalScore(score);
        request.setQuestions(List.of(question));
        return request;
    }
}
