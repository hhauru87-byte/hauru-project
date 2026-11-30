package com.lzh.models.homework.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.homework.mapper.HomeworkMapper;
import com.lzh.models.homework.pojo.entity.HomeworkEntity;
import com.lzh.models.homework.pojo.vo.reqvo.HomeworkAnswerReq;
import com.lzh.models.homework.pojo.vo.reqvo.HomeworkCreateReq;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkClassOptionVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkLessonVo;
import com.lzh.models.homework.pojo.vo.resvo.HomeworkRecordVo;
import com.lzh.models.homework.service.impl.HomeworkServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 作业发布的上课日、文件目录与答案目录安全测试。 */
class HomeworkServiceImplTest {

    private HomeworkMapper mapper;
    private HomeworkServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(HomeworkMapper.class);
        service = new HomeworkServiceImpl(mapper);
    }

    @Test
    void createsHomeworkFromActualClassLesson() {
        LocalDate date = LocalDate.of(2026, 8, 28);
        when(mapper.selectClassOption(22L)).thenReturn(classOption());
        when(mapper.selectClassLesson(22L, date)).thenReturn(lesson(date));
        when(mapper.countDuplicate(22L, date)).thenReturn(0L);
        when(mapper.insertHomework(any())).thenAnswer(invocation -> {
            invocation.<HomeworkEntity>getArgument(0).setId(91L);
            return 1;
        });

        Long id = service.create(createRequest(date));

        assertEquals(91L, id);
        ArgumentCaptor<HomeworkEntity> captor = ArgumentCaptor.forClass(HomeworkEntity.class);
        verify(mapper).insertHomework(captor.capture());
        assertEquals("Spring Boot 接口开发", captor.getValue().getClassContent());
    }

    @Test
    void rejectsDateWithoutNormalClassLesson() {
        LocalDate date = LocalDate.of(2026, 8, 30);
        when(mapper.selectClassOption(22L)).thenReturn(classOption());
        when(mapper.selectClassLesson(22L, date)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.create(createRequest(date)));

        assertEquals(CommonCode.HOMEWORK_LESSON_REQUIRED.getCode(), exception.getCode());
        verify(mapper, never()).insertHomework(any());
    }

    @Test
    void rejectsAnswerObjectFromAnotherHomeworkDirectory() {
        HomeworkRecordVo record = new HomeworkRecordVo();
        record.setId(91L);
        when(mapper.selectHomeworkById(91L)).thenReturn(record);
        HomeworkAnswerReq req = new HomeworkAnswerReq();
        req.setAnswerObjectKey("homework/answer/92/20260828/answer.pdf");
        req.setAnswerFileName("answer.pdf");
        req.setAnswerStudentVisible(true);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.publishAnswer(91L, req));

        assertEquals(CommonCode.TOS_OBJECT_KEY_INVALID.getCode(), exception.getCode());
        verify(mapper, never()).updateAnswer(any(), any(), any(), any());
    }

    private HomeworkCreateReq createRequest(LocalDate date) {
        HomeworkCreateReq req = new HomeworkCreateReq();
        req.setTitle("接口作业");
        req.setContentObjectKey("homework/content/22/20260828/homework.pdf");
        req.setContentFileName("homework.pdf");
        req.setClassId(22L);
        req.setHomeworkDate(date);
        req.setStartTime(LocalDateTime.of(date, java.time.LocalTime.MIN));
        req.setDeadline(LocalDateTime.of(date, java.time.LocalTime.of(23, 59)));
        return req;
    }

    private HomeworkClassOptionVo classOption() {
        HomeworkClassOptionVo option = new HomeworkClassOptionVo();
        option.setClassId(22L);
        option.setClassPeriod("22期");
        option.setCourseId(7L);
        option.setCourseName("Java+AI");
        option.setTeachingMode("OFFLINE");
        return option;
    }

    private HomeworkLessonVo lesson(LocalDate date) {
        HomeworkLessonVo lesson = new HomeworkLessonVo();
        lesson.setScheduleId(100L);
        lesson.setClassId(22L);
        lesson.setScheduleDate(date);
        lesson.setCourseContent("Spring Boot 接口开发");
        lesson.setAlreadyPublished(false);
        return lesson;
    }
}
