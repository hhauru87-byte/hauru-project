package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.CourseHomeworkTemplateMapper;
import com.lzh.models.campus.mapper.CourseMapper;
import com.lzh.models.campus.pojo.entity.CourseDetailEntity;
import com.lzh.models.campus.pojo.entity.CourseEntity;
import com.lzh.models.campus.pojo.entity.CourseHomeworkTemplateEntity;
import com.lzh.models.campus.pojo.vo.reqvo.CourseHomeworkTemplateSaveReq;
import com.lzh.models.campus.service.impl.CourseHomeworkTemplateServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 课程作业标准维度、路径归属和唯一性测试。 */
class CourseHomeworkTemplateServiceTest {

    private CourseMapper courseMapper;
    private CourseHomeworkTemplateMapper templateMapper;
    private CourseHomeworkTemplateServiceImpl service;

    @BeforeEach
    void setUp() {
        courseMapper = mock(CourseMapper.class);
        templateMapper = mock(CourseHomeworkTemplateMapper.class);
        service = new CourseHomeworkTemplateServiceImpl(courseMapper, templateMapper);
    }

    @Test
    void createsOfflineTemplateForExistingDay() {
        CourseEntity course = course(7L, "OFFLINE");
        CourseDetailEntity detail = new CourseDetailEntity();
        detail.setDayNumber(3);
        when(courseMapper.selectCourseById(7L)).thenReturn(course);
        when(courseMapper.selectCourseDetails(7L, "OFFLINE")).thenReturn(List.of(detail));
        when(templateMapper.countDimension(any(), isNull())).thenReturn(0L);
        when(templateMapper.insert(any())).thenAnswer(invocation -> {
            invocation.<CourseHomeworkTemplateEntity>getArgument(0).setId(88L);
            return 1;
        });

        Long id = service.create(7L, request(3, null,
                "course/homework-template/7/20260828/day3.md"));

        assertEquals(88L, id);
        ArgumentCaptor<CourseHomeworkTemplateEntity> captor = ArgumentCaptor.forClass(CourseHomeworkTemplateEntity.class);
        verify(templateMapper).insert(captor.capture());
        assertEquals(3, captor.getValue().getDayNumber());
        assertNull(captor.getValue().getStageName());
    }

    @Test
    void rejectsObjectKeyBelongingToAnotherCourse() {
        when(courseMapper.selectCourseById(7L)).thenReturn(course(7L, "OFFLINE"));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.create(7L, request(1, null,
                        "course/homework-template/8/20260828/day1.md")));

        assertEquals(CommonCode.TOS_OBJECT_KEY_INVALID.getCode(), exception.getCode());
        verify(templateMapper, never()).insert(any());
    }

    private CourseEntity course(Long id, String mode) {
        CourseEntity course = new CourseEntity();
        course.setId(id);
        course.setTeachingMode(mode);
        return course;
    }

    private CourseHomeworkTemplateSaveReq request(Integer day, String stage, String objectKey) {
        CourseHomeworkTemplateSaveReq req = new CourseHomeworkTemplateSaveReq();
        req.setDayNumber(day);
        req.setStageName(stage);
        req.setContentObjectKey(objectKey);
        req.setContentFileName("standard.md");
        req.setStatus("ACTIVE");
        return req;
    }
}
