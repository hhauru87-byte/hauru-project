package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.DutyMapper;
import com.lzh.models.campus.pojo.vo.reqvo.DutySaveReq;
import com.lzh.models.campus.service.impl.DutyServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/** 通用值班 CRUD 的唯一性行为测试。 */
@ExtendWith(MockitoExtension.class)
class DutyCrudServiceTest {
    @Mock private DutyMapper dutyMapper;
    @InjectMocks private DutyServiceImpl dutyService;

    /** 校区统一值班的 class_id 为空，必须由业务层保证同校区当天唯一。 */
    @Test
    void shouldRejectDuplicateCampusDuty() {
        LocalDate date = LocalDate.of(2026, 9, 7);
        when(dutyMapper.countCampus(2L)).thenReturn(1L);
        when(dutyMapper.countDuplicateDuty(null, 2L, date, "EVENING_STUDY_CAMPUS", null)).thenReturn(1L);
        DutySaveReq req = new DutySaveReq(); req.setCampusId(2L); req.setTeacherId(9L);
        req.setDutyDate(date); req.setDutyType("EVENING_STUDY_CAMPUS");

        BusinessException exception = assertThrows(BusinessException.class, () -> dutyService.createDuty(req));

        assertEquals(CommonCode.CLASS_DUTY_DUPLICATE.getCode(), exception.getCode());
    }
}
