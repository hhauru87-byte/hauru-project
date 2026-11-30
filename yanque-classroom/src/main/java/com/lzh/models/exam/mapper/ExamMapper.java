package com.lzh.models.exam.mapper;

import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 考试题库、试卷、场次和阅卷的数据访问接口。 */
public interface ExamMapper {
    List<Map<String, Object>> selectCourses();
    List<String> selectCourseStages(@Param("courseId") Long courseId);
    List<Map<String, Object>> selectClasses();
    List<Map<String, Object>> selectInvigilators();

    List<Map<String, Object>> selectQuestions(@Param("type") String type, @Param("courseId") Long courseId,
                                               @Param("stageName") String stageName,
                                               @Param("difficulty") String difficulty, @Param("status") String status,
                                               @Param("keyword") String keyword);
    Map<String, Object> selectQuestion(@Param("id") Long id);
    List<Map<String, Object>> selectQuestionOptions(@Param("questionId") Long questionId);
    List<Map<String, Object>> selectQuestionCourses(@Param("questionId") Long questionId);
    int insertQuestion(@Param("data") Map<String, Object> data);
    int updateQuestion(@Param("id") Long id, @Param("data") Map<String, Object> data);
    int updateQuestionStatus(@Param("id") Long id, @Param("status") String status);
    int insertQuestionOption(@Param("questionId") Long questionId, @Param("key") String key,
                             @Param("content") String content, @Param("sortOrder") Integer sortOrder);
    int insertQuestionCourse(@Param("questionId") Long questionId, @Param("courseId") Long courseId,
                             @Param("stageName") String stageName);
    int deleteQuestionOptions(@Param("questionId") Long questionId);
    int deleteQuestionCourses(@Param("questionId") Long questionId);
    int deleteQuestion(@Param("id") Long id);
    long countQuestionPaperUses(@Param("questionId") Long questionId);

    List<Map<String, Object>> selectPapers(@Param("courseId") Long courseId, @Param("keyword") String keyword);
    Map<String, Object> selectPaper(@Param("id") Long id);
    List<Map<String, Object>> selectPaperQuestions(@Param("paperId") Long paperId);
    int insertPaper(@Param("data") Map<String, Object> data);
    int updatePaper(@Param("id") Long id, @Param("data") Map<String, Object> data);
    int insertPaperQuestion(@Param("paperId") Long paperId, @Param("questionId") Long questionId,
                            @Param("score") BigDecimal score);
    int deletePaperQuestions(@Param("paperId") Long paperId);
    int deletePaper(@Param("id") Long id);
    long countPaperExamUses(@Param("paperId") Long paperId);

    List<Map<String, Object>> selectExams(@Param("classId") Long classId, @Param("keyword") String keyword);
    Map<String, Object> selectExam(@Param("id") Long id);
    int insertExam(@Param("data") Map<String, Object> data);
    int updateExam(@Param("id") Long id, @Param("data") Map<String, Object> data);
    int updateAnswerVisible(@Param("id") Long id, @Param("answerVisible") Boolean answerVisible);
    int deleteExam(@Param("id") Long id);
    long countExamRecords(@Param("examId") Long examId);
    long countClassExamOverlap(@Param("classId") Long classId, @Param("startTime") LocalDateTime startTime,
                               @Param("endTime") LocalDateTime endTime, @Param("excludeId") Long excludeId);

    List<Map<String, Object>> selectSubmissions(@Param("examId") Long examId);
    Map<String, Object> selectSubmission(@Param("recordId") Long recordId);
    List<Map<String, Object>> selectSubmissionAnswers(@Param("recordId") Long recordId);
    Map<String, Object> selectAnswerForGrade(@Param("answerId") Long answerId);
    int updateAnswerScore(@Param("answerId") Long answerId, @Param("score") BigDecimal score);
    int finishGrading(@Param("recordId") Long recordId);
}
