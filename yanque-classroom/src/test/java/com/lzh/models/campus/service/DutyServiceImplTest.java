package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.DutyMapper;
import com.lzh.models.campus.pojo.entity.DutyScheduleCandidate;
import com.lzh.models.campus.pojo.vo.reqvo.DailyDutyItemReq;
import com.lzh.models.campus.pojo.vo.reqvo.DailyDutySaveReq;
import com.lzh.models.campus.service.impl.DutyServiceImpl;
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

/** 日期值班覆盖保存的核心约束测试。 */
@ExtendWith(MockitoExtension.class)
class DutyServiceImplTest {
    @Mock private DutyMapper dutyMapper;
    @InjectMocks private DutyServiceImpl dutyService;

    /** 同一讲师不能在相交时间段同时承担两个班级值班。 */
    @Test
    void shouldRejectOverlappingDailyDutiesForSameTeacher() {
        LocalDate date = LocalDate.of(2026, 9, 7);
        when(dutyMapper.selectDutyScheduleCandidates(date)).thenReturn(List.of(
                candidate(1L, 2L, "Java 01", "西湖校区", "CLASS"),
                candidate(3L, 2L, "Java 02", "西湖校区", "CLASS")));
        DailyDutySaveReq req = new DailyDutySaveReq();
        req.setDutyDate(date);
        req.setClassDutyList(List.of(classDuty(1L, 9L), classDuty(3L, 9L)));
        req.setCampusDutyList(List.of());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> dutyService.saveDailyDuties(req));

        assertEquals(CommonCode.CLASS_DUTY_TEACHER_CONFLICT.getCode(), exception.getCode());
    }

    /** 自习日班级值班只能保存到当天确实为 SELF_STUDY 的班级。 */
    @Test
    void shouldRejectSelfStudyDutyForClassSchedule() {
        LocalDate date = LocalDate.of(2026, 9, 7);
        when(dutyMapper.selectDutyScheduleCandidates(date)).thenReturn(List.of(
                candidate(1L, 2L, "Java 01", "西湖校区", "CLASS")));
        DailyDutyItemReq item = classDuty(1L, 9L);
        item.setDutyType("SELF_STUDY_CLASS");
        DailyDutySaveReq req = new DailyDutySaveReq();
        req.setDutyDate(date); req.setClassDutyList(List.of(item)); req.setCampusDutyList(List.of());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> dutyService.saveDailyDuties(req));

        assertEquals(CommonCode.CLASS_DUTY_SCHEDULE_MISMATCH.getCode(), exception.getCode());
    }

    private DailyDutyItemReq classDuty(Long classId, Long teacherId) {
        DailyDutyItemReq item = new DailyDutyItemReq();
        item.setClassId(classId); item.setTeacherId(teacherId);
        item.setDutyType("EVENING_STUDY_CLASS"); return item;
    }

    private DutyScheduleCandidate candidate(Long classId, Long campusId, String classPeriod,
                                            String campusLocation, String scheduleType) {
        DutyScheduleCandidate item = new DutyScheduleCandidate();
        item.setClassId(classId); item.setCampusId(campusId); item.setClassPeriod(classPeriod);
        item.setCampusLocation(campusLocation); item.setScheduleType(scheduleType); return item;
    }
}
