package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.ClassMapper;
import com.lzh.models.campus.mapper.CourseMapper;
import com.lzh.models.campus.pojo.entity.ClassEntity;
import com.lzh.models.campus.pojo.entity.ClassScheduleEntity;
import com.lzh.models.campus.pojo.vo.reqvo.ClassScheduleAdjustReq;
import com.lzh.models.campus.pojo.vo.reqvo.TemporaryLessonReq;
import com.lzh.models.campus.pojo.vo.resvo.ClassScheduleSummaryVo;
import com.lzh.models.campus.service.impl.ClassServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 固定自习/休息日与普通休息日提前上课的排课规则回归测试。 */
@ExtendWith(MockitoExtension.class)
class ScheduleRuleGuardServiceTest {
    @Mock private ClassMapper classMapper;
    @Mock private CourseMapper courseMapper;
    @InjectMocks private ClassServiceImpl classService;

    /** 周日是整期固定休息日，不能通过临时加课绕过。 */
    @Test
    void shouldRejectTemporaryLessonOnFixedSunday() {
        LocalDate sunday = LocalDate.of(2026, 7, 5);
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.selectClassSchedules(1L)).thenReturn(List.of(
                schedule(sunday, "REST", null, "休息")));
        when(classMapper.selectConfigValue("teaching.schedule.rule")).thenReturn(rule());
        TemporaryLessonReq req = new TemporaryLessonReq();
        req.setTeacherId(9L); req.setCourseContent("周日临时课");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> classService.addTemporaryLesson(1L, sunday, req));

        assertEquals(CommonCode.CLASS_SCHEDULE_ADJUST_INVALID.getCode(), exception.getCode());
    }

    /** 周四固定自习不能被修改为正常上课。 */
    @Test
    void shouldRejectChangingFixedThursdaySelfStudyToClass() {
        LocalDate thursday = LocalDate.of(2026, 7, 2);
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.selectClassSchedules(1L)).thenReturn(List.of(
                schedule(thursday, "SELF_STUDY", null, "自习"),
                schedule(LocalDate.of(2026, 7, 3), "CLASS", 11L, "第一课")));
        when(classMapper.selectConfigValue("teaching.schedule.rule")).thenReturn(rule());
        ClassScheduleAdjustReq req = new ClassScheduleAdjustReq(); req.setClassType("CLASS");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> classService.adjustSchedule(1L, thursday, req));

        assertEquals(CommonCode.CLASS_SCHEDULE_ADJUST_INVALID.getCode(), exception.getCode());
    }

    /** 普通休息日改为上课应消耗下一节课程，使尾部日期前移而不是新增总课时。 */
    @Test
    void shouldShortenScheduleWhenFridayRestBecomesClass() {
        LocalDate friday = LocalDate.of(2026, 7, 3);
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.selectClassSchedules(1L)).thenReturn(List.of(
                schedule(friday, "REST", null, "临时休息"),
                schedule(LocalDate.of(2026, 7, 4), "CLASS", 11L, "第一课"),
                schedule(LocalDate.of(2026, 7, 5), "REST", null, "休息"),
                schedule(LocalDate.of(2026, 7, 6), "CLASS", 12L, "第二课")));
        when(classMapper.selectConfigValue("teaching.schedule.rule")).thenReturn(rule());
        when(classMapper.insertClassSchedules(anyList())).thenAnswer(invocation ->
                ((List<?>) invocation.getArgument(0)).size());
        when(classMapper.selectScheduleSummary(1L)).thenReturn(new ClassScheduleSummaryVo());
        ClassScheduleAdjustReq req = new ClassScheduleAdjustReq(); req.setClassType("CLASS");

        classService.adjustSchedule(1L, friday, req);

        ArgumentCaptor<List<ClassScheduleEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(classMapper).insertClassSchedules(captor.capture());
        List<ClassScheduleEntity> rebuilt = captor.getValue();
        assertEquals(2, rebuilt.size());
        assertEquals(List.of("第一课", "第二课"),
                rebuilt.stream().map(ClassScheduleEntity::getCourseContent).toList());
        assertEquals(LocalDate.of(2026, 7, 4), rebuilt.get(1).getScheduleDate());
    }

    private String rule() {
        return "{\"classDays\":[1,2,3,5,6],\"selfStudyDays\":[4],\"restDays\":[7],\"holidayRest\":true}";
    }

    private ClassEntity clazz() {
        ClassEntity entity = new ClassEntity(); entity.setId(1L);
        entity.setCampusId(2L); entity.setCourseId(7L); return entity;
    }

    private ClassScheduleEntity schedule(LocalDate date, String type, Long detailId, String content) {
        ClassScheduleEntity entity = new ClassScheduleEntity(); entity.setClassId(1L);
        entity.setScheduleDate(date); entity.setClassType(type);
        entity.setCourseDetailId(detailId); entity.setCourseContent(content); return entity;
    }
}
