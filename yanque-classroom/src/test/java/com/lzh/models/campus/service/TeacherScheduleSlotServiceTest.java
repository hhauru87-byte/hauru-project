package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.TeachingManagementMapper;
import com.lzh.models.campus.service.impl.TeachingManagementServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 老师排课槽位同样遵守 45 天查询边界。 */
@ExtendWith(MockitoExtension.class)
class TeacherScheduleSlotServiceTest {
    @Mock private TeachingManagementMapper teachingManagementMapper;
    @InjectMocks private TeachingManagementServiceImpl teachingManagementService;

    @Test
    void shouldRejectSlotRangeLongerThanFortyFiveDays() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> teachingManagementService.listTeacherScheduleSlots(
                        LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 16)));

        assertEquals(CommonCode.PARAM_ERROR.getCode(), exception.getCode());
    }
}
