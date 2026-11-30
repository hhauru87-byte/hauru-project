package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.TeachingManagementMapper;
import com.lzh.models.campus.pojo.entity.TeacherScheduleRow;
import com.lzh.models.campus.pojo.vo.resvo.TeacherScheduleVo;
import com.lzh.models.campus.service.impl.TeachingManagementServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/** 老师课表聚合与查询边界测试。 */
@ExtendWith(MockitoExtension.class)
class TeachingManagementServiceImplTest {
    @Mock private TeachingManagementMapper teachingManagementMapper;
    @InjectMocks private TeachingManagementServiceImpl teachingManagementService;

    /** 同一位老师的跨班课程必须聚合在一个老师节点下。 */
    @Test
    void shouldGroupScheduleRowsByTeacher() {
        LocalDate start = LocalDate.of(2026, 9, 1);
        LocalDate end = LocalDate.of(2026, 9, 3);
        when(teachingManagementMapper.selectTeacherScheduleRows(start, end)).thenReturn(List.of(
                row(8L, "李老师", 1L, "Java 01", start, "Spring"),
                row(8L, "李老师", 2L, "Java 02", start.plusDays(1), "MyBatis"),
                row(9L, "王老师", 1L, "Java 01", start.plusDays(2), "Redis")));

        List<TeacherScheduleVo> result = teachingManagementService.listTeacherSchedules(start, end);

        assertEquals(2, result.size());
        assertEquals(2, result.get(0).getTeacherDetailList().size());
        assertEquals("Java 02", result.get(0).getTeacherDetailList().get(1).getClassPeriod());
    }

    /** 老师课表最多查询 45 个自然日，避免一次绘制过宽时间轴。 */
    @Test
    void shouldRejectTeacherScheduleRangeLongerThanFortyFiveDays() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> teachingManagementService.listTeacherSchedules(
                        LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 16)));
        assertEquals(CommonCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    private TeacherScheduleRow row(Long teacherId, String teacherName, Long classId,
                                   String classPeriod, LocalDate date, String content) {
        TeacherScheduleRow row = new TeacherScheduleRow();
        row.setTeacherId(teacherId); row.setTeacherName(teacherName);
        row.setClassId(classId); row.setClassPeriod(classPeriod);
        row.setTeachingDate(date); row.setCourseContent(content);
        return row;
    }
}
