package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.CourseMapper;
import com.lzh.models.campus.pojo.entity.CourseDetailEntity;
import com.lzh.models.campus.pojo.entity.CourseEntity;
import com.lzh.models.campus.pojo.vo.reqvo.CourseDetailCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CourseDetailPositionReq;
import com.lzh.models.campus.service.impl.CourseServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 课程详情动态排序和引用保护测试。 */
@ExtendWith(MockitoExtension.class)
class CourseServiceImplTest {

    @Mock
    private CourseMapper courseMapper;
    @Mock
    private CourseScheduleExcelExporter excelExporter;
    @InjectMocks
    private CourseServiceImpl courseService;

    /** 在线下课程第 2 天插入时，原第 2 天及之后必须整体后移。 */
    @Test
    void shouldShiftFollowingDetailsWhenInsertingAtPosition() {
        CourseEntity course = course(1L, "OFFLINE");
        CourseDetailCreateReq req = new CourseDetailCreateReq();
        req.setStageName("Spring Boot");
        req.setDayNumber(2);
        req.setClassContent("Web 与参数校验");
        when(courseMapper.selectCourseByIdForUpdate(1L)).thenReturn(course);
        when(courseMapper.countCourseDetails(1L)).thenReturn(4);
        when(courseMapper.insertCourseDetail(any(CourseDetailEntity.class))).thenAnswer(invocation -> {
            CourseDetailEntity detail = invocation.getArgument(0);
            assertEquals(2, detail.getDayNumber());
            detail.setId(21L);
            return 1;
        });

        assertEquals(21L, courseService.createCourseDetail(1L, req));
        verify(courseMapper).increaseDayNumbersFrom(1L, 2);
    }

    /** 将第 4 天移动到第 2 天时，只后移原第 2 到第 3 天。 */
    @Test
    void shouldMoveDetailEarlierAndShiftAffectedRange() {
        CourseEntity course = course(1L, "OFFLINE");
        CourseDetailEntity detail = detail(9L, 1L, 4);
        CourseDetailPositionReq req = new CourseDetailPositionReq();
        req.setDayNumber(2);
        when(courseMapper.selectCourseByIdForUpdate(1L)).thenReturn(course);
        when(courseMapper.selectCourseDetail(1L, 9L)).thenReturn(detail);
        when(courseMapper.countCourseDetails(1L)).thenReturn(5);
        when(courseMapper.updateCourseDetailDay(eq(9L), anyInt())).thenReturn(1);

        courseService.moveCourseDetail(1L, 9L, req);

        verify(courseMapper).updateCourseDetailDay(9L, -1);
        verify(courseMapper).increaseDayNumbersBetween(1L, 2, 3);
        verify(courseMapper).updateCourseDetailDay(9L, 2);
        verify(courseMapper, never()).decreaseDayNumbersBetween(1L, 5, 2);
    }

    /** 删除第 3 天后，后续所有详情必须前移一位。 */
    @Test
    void shouldCloseDayGapAfterDelete() {
        CourseEntity course = course(1L, "OFFLINE");
        CourseDetailEntity detail = detail(9L, 1L, 3);
        when(courseMapper.selectCourseByIdForUpdate(1L)).thenReturn(course);
        when(courseMapper.selectCourseDetail(1L, 9L)).thenReturn(detail);
        when(courseMapper.countDetailScheduleReferences(9L)).thenReturn(0L);
        when(courseMapper.deleteCourseDetail(9L)).thenReturn(1);

        courseService.deleteCourseDetail(1L, 9L);

        verify(courseMapper).decreaseDayNumbersAfter(1L, 3);
    }

    /** 已进入实际课表的详情不允许删除，防止课表失去课程来源。 */
    @Test
    void shouldRejectDeletingScheduledDetail() {
        CourseEntity course = course(1L, "OFFLINE");
        CourseDetailEntity detail = detail(9L, 1L, 3);
        when(courseMapper.selectCourseByIdForUpdate(1L)).thenReturn(course);
        when(courseMapper.selectCourseDetail(1L, 9L)).thenReturn(detail);
        when(courseMapper.countDetailScheduleReferences(9L)).thenReturn(2L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> courseService.deleteCourseDetail(1L, 9L));

        assertEquals(CommonCode.COURSE_DETAIL_IN_USE.getCode(), exception.getCode());
        verify(courseMapper, never()).deleteCourseDetail(9L);
    }

    /** 线上课程没有 day_number，不接受位置调整接口。 */
    @Test
    void shouldRejectMovingOnlineDetail() {
        CourseEntity course = course(2L, "ONLINE");
        CourseDetailPositionReq req = new CourseDetailPositionReq();
        req.setDayNumber(1);
        when(courseMapper.selectCourseByIdForUpdate(2L)).thenReturn(course);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> courseService.moveCourseDetail(2L, 11L, req));

        assertEquals(CommonCode.COURSE_DETAIL_POSITION_INVALID.getCode(), exception.getCode());
    }

    private CourseEntity course(Long id, String mode) {
        CourseEntity course = new CourseEntity();
        course.setId(id);
        course.setTeachingMode(mode);
        return course;
    }

    private CourseDetailEntity detail(Long id, Long courseId, Integer dayNumber) {
        CourseDetailEntity detail = new CourseDetailEntity();
        detail.setId(id);
        detail.setCourseId(courseId);
        detail.setDayNumber(dayNumber);
        return detail;
    }
}
