package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.ClassMapper;
import com.lzh.models.campus.mapper.CourseMapper;
import com.lzh.models.campus.pojo.entity.ClassEntity;
import com.lzh.models.campus.pojo.entity.ClassScheduleEntity;
import com.lzh.models.campus.pojo.entity.CourseDetailEntity;
import com.lzh.models.campus.pojo.entity.CourseEntity;
import com.lzh.models.campus.pojo.vo.reqvo.ClassDutySaveReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassScheduleAdjustReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassScheduleGenerateReq;
import com.lzh.models.campus.pojo.vo.reqvo.ClassStageTeacherReq;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 班级关联保护、动态排课、值班和讲师冲突测试。 */
@ExtendWith(MockitoExtension.class)
class ClassServiceImplTest {

    @Mock
    private ClassMapper classMapper;
    @Mock
    private CourseMapper courseMapper;
    @InjectMocks
    private ClassServiceImpl classService;

    /** 班级仍有实际课表时必须拒绝删除。 */
    @Test
    void shouldRejectDeletingClassWithSchedules() {
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.countClassSchedules(1L)).thenReturn(3L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> classService.deleteClass(1L));

        assertEquals(CommonCode.CLASS_IN_USE.getCode(), exception.getCode());
        verify(classMapper, never()).deleteClass(1L);
    }

    /** 周五开课时，第二个课程详情应跳过周六自习和周日休息，排到周一。 */
    @Test
    void shouldGenerateScheduleWithoutConsumingDetailsOnNonClassDays() {
        ClassEntity clazz = clazz();
        CourseEntity course = course();
        List<CourseDetailEntity> details = List.of(
                detail(11L, 1, "Java 基础"), detail(12L, 2, "Spring Boot"));
        ClassScheduleSummaryVo summary = new ClassScheduleSummaryVo();
        summary.setTotalCount(4L);
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz);
        when(courseMapper.selectCourseById(7L)).thenReturn(course);
        when(courseMapper.selectCourseDetails(7L, "OFFLINE")).thenReturn(details);
        when(classMapper.selectConfigValue("teaching.schedule.rule")).thenReturn(
                "{\"classDays\":[1,2,3,4,5],\"selfStudyDays\":[6],\"restDays\":[7],\"holidayRest\":true}");
        when(classMapper.insertClassSchedules(anyList())).thenAnswer(invocation ->
                ((List<?>) invocation.getArgument(0)).size());
        when(classMapper.selectScheduleSummary(1L)).thenReturn(summary);

        ClassScheduleGenerateReq req = new ClassScheduleGenerateReq();
        req.setFirstClassDate(LocalDate.of(2026, 9, 4));
        assertEquals(4L, classService.generateSchedules(1L, req).getTotalCount());

        ArgumentCaptor<List<ClassScheduleEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(classMapper).insertClassSchedules(captor.capture());
        List<ClassScheduleEntity> rows = captor.getValue();
        assertEquals(List.of("CLASS", "SELF_STUDY", "REST", "CLASS"),
                rows.stream().map(ClassScheduleEntity::getClassType).toList());
        assertEquals(11L, rows.get(0).getCourseDetailId());
        assertEquals(12L, rows.get(3).getCourseDetailId());
    }

    /** 已有值班时不能覆盖课表，避免值班日期失去对应日程。 */
    @Test
    void shouldRejectScheduleOverwriteWhenDutiesExist() {
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(courseMapper.selectCourseById(7L)).thenReturn(course());
        when(courseMapper.selectCourseDetails(7L, "OFFLINE")).thenReturn(
                List.of(detail(11L, 1, "Java 基础")));
        when(classMapper.countClassSchedules(1L)).thenReturn(5L);
        when(classMapper.countClassDuties(1L)).thenReturn(1L);
        ClassScheduleGenerateReq req = new ClassScheduleGenerateReq();
        req.setFirstClassDate(LocalDate.of(2026, 9, 4));
        req.setOverwrite(true);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> classService.generateSchedules(1L, req));

        assertEquals(CommonCode.CLASS_SCHEDULE_HAS_DUTIES.getCode(), exception.getCode());
        verify(classMapper, never()).deleteClassSchedules(1L);
    }

    /** 自习日值班只能落在课表标记为 SELF_STUDY 的日期。 */
    @Test
    void shouldRejectSelfStudyDutyOnClassDay() {
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.countActiveUserRole(9L, "TEACHER")).thenReturn(1L);
        when(classMapper.selectScheduleType(1L, LocalDate.of(2026, 9, 5))).thenReturn("CLASS");
        ClassDutySaveReq req = new ClassDutySaveReq();
        req.setTeacherId(9L);
        req.setDutyDate(LocalDate.of(2026, 9, 5));
        req.setDutyType("SELF_STUDY_CLASS");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> classService.createDuty(1L, req));

        assertEquals(CommonCode.CLASS_DUTY_SCHEDULE_MISMATCH.getCode(), exception.getCode());
        verify(classMapper, never()).insertClassDuty(org.mockito.ArgumentMatchers.any());
    }

    /** 阶段日期与其它班级冲突时不能给讲师重复排课。 */
    @Test
    void shouldRejectTeacherWithScheduleConflict() {
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.countClassStage(1L, "Java 基础")).thenReturn(10L);
        when(classMapper.countActiveUserRole(9L, "TEACHER")).thenReturn(1L);
        when(classMapper.countStageTeacherConflict(1L, "Java 基础", 9L)).thenReturn(1L);
        ClassStageTeacherReq req = new ClassStageTeacherReq();
        req.setTeacherId(9L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> classService.assignStageTeacher(1L, "Java 基础", req));

        assertEquals(CommonCode.CLASS_TEACHER_SCHEDULE_CONFLICT.getCode(), exception.getCode());
        verify(classMapper, never()).assignStageTeacher(1L, "Java 基础", 9L);
    }

    /** 普通休息日改为上课后，下一节课程应前移并缩短课表。 */
    @Test
    void shouldPullFollowingCourseForwardWhenNonClassDayBecomesClass() {
        LocalDate restDate = LocalDate.of(2026, 9, 4);
        List<ClassScheduleEntity> current = List.of(
                schedule(restDate, "REST", null, "临时休息"),
                schedule(LocalDate.of(2026, 9, 5), "CLASS", 12L, "第二课"),
                schedule(LocalDate.of(2026, 9, 6), "REST", null, "休息"));
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.selectClassSchedules(1L)).thenReturn(current);
        when(classMapper.selectConfigValue("teaching.schedule.rule")).thenReturn(
                "{\"classDays\":[1,2,3,5,6],\"selfStudyDays\":[4],\"restDays\":[7],\"holidayRest\":true}");
        when(classMapper.insertClassSchedules(anyList())).thenAnswer(invocation ->
                ((List<?>) invocation.getArgument(0)).size());
        when(classMapper.selectScheduleSummary(1L)).thenReturn(new ClassScheduleSummaryVo());
        ClassScheduleAdjustReq req = new ClassScheduleAdjustReq();
        req.setClassType("CLASS");

        classService.adjustSchedule(1L, restDate, req);

        ArgumentCaptor<List<ClassScheduleEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(classMapper).insertClassSchedules(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals(restDate, captor.getValue().get(0).getScheduleDate());
        assertEquals(12L, captor.getValue().get(0).getCourseDetailId());
        verify(classMapper).deleteClassSchedulesFromDate(1L, restDate);
    }

    /** 上课日改为自习后，当前及后续课程应顺延到后面的合法上课日。 */
    @Test
    void shouldPushCoursesBackwardWhenClassDayBecomesSelfStudy() {
        LocalDate changedDate = LocalDate.of(2026, 9, 4);
        List<ClassScheduleEntity> current = List.of(
                schedule(changedDate, "CLASS", 11L, "第一课"),
                schedule(LocalDate.of(2026, 9, 5), "SELF_STUDY", null, "自习"),
                schedule(LocalDate.of(2026, 9, 6), "REST", null, "休息"),
                schedule(LocalDate.of(2026, 9, 7), "CLASS", 12L, "第二课"));
        when(classMapper.selectClassByIdForUpdate(1L)).thenReturn(clazz());
        when(classMapper.selectClassSchedules(1L)).thenReturn(current);
        when(classMapper.selectConfigValue("teaching.schedule.rule")).thenReturn(
                "{\"classDays\":[1,2,3,4,5],\"selfStudyDays\":[6],\"restDays\":[7],\"holidayRest\":true}");
        when(classMapper.insertClassSchedules(anyList())).thenAnswer(invocation ->
                ((List<?>) invocation.getArgument(0)).size());
        when(classMapper.selectScheduleSummary(1L)).thenReturn(new ClassScheduleSummaryVo());
        ClassScheduleAdjustReq req = new ClassScheduleAdjustReq();
        req.setClassType("SELF_STUDY");

        classService.adjustSchedule(1L, changedDate, req);

        ArgumentCaptor<List<ClassScheduleEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(classMapper).insertClassSchedules(captor.capture());
        List<ClassScheduleEntity> rebuilt = captor.getValue();
        assertEquals(List.of("SELF_STUDY", "SELF_STUDY", "REST", "CLASS", "CLASS"),
                rebuilt.stream().map(ClassScheduleEntity::getClassType).toList());
        assertEquals(11L, rebuilt.get(3).getCourseDetailId());
        assertEquals(12L, rebuilt.get(4).getCourseDetailId());
    }
    private ClassEntity clazz() {
        ClassEntity entity = new ClassEntity();
        entity.setId(1L);
        entity.setCampusId(2L);
        entity.setCourseId(7L);
        entity.setHeadTeacherId(8L);
        return entity;
    }

    private CourseEntity course() {
        CourseEntity entity = new CourseEntity();
        entity.setId(7L);
        entity.setTeachingMode("OFFLINE");
        return entity;
    }

    private ClassScheduleEntity schedule(LocalDate date, String type, Long detailId, String content) {
        ClassScheduleEntity entity = new ClassScheduleEntity();
        entity.setClassId(1L);
        entity.setScheduleDate(date);
        entity.setClassType(type);
        entity.setCourseDetailId(detailId);
        entity.setCourseContent(content);
        return entity;
    }
    private CourseDetailEntity detail(Long id, int dayNumber, String content) {
        CourseDetailEntity entity = new CourseDetailEntity();
        entity.setId(id);
        entity.setCourseId(7L);
        entity.setDayNumber(dayNumber);
        entity.setStageName("阶段");
        entity.setClassContent(content);
        return entity;
    }
}
