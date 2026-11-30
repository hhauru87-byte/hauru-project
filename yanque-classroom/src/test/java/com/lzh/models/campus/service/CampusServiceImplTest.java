package com.lzh.models.campus.service;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.campus.mapper.CampusMapper;
import com.lzh.models.campus.pojo.entity.CampusEntity;
import com.lzh.models.campus.pojo.vo.reqvo.CampusCreateReq;
import com.lzh.models.campus.service.impl.CampusServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 校区业务边界测试。
 */
@ExtendWith(MockitoExtension.class)
class CampusServiceImplTest {

    @Mock
    private CampusMapper campusMapper;

    @InjectMocks
    private CampusServiceImpl campusService;

    /** 验证新增校区会规范文本并返回数据库生成的主键。 */
    @Test
    void shouldCreateCampusWithTrimmedFields() {
        CampusCreateReq req = new CampusCreateReq();
        req.setCampusLocation("  杭州市余杭区  ");
        req.setManagerName("  燕小雀  ");
        req.setManagerPhone("  13800138000  ");

        when(campusMapper.insert(any(CampusEntity.class))).thenAnswer(invocation -> {
            CampusEntity campus = invocation.getArgument(0);
            assertEquals("杭州市余杭区", campus.getCampusLocation());
            assertEquals("燕小雀", campus.getManagerName());
            assertEquals("13800138000", campus.getManagerPhone());
            campus.setId(9L);
            return 1;
        });

        assertEquals(9L, campusService.createCampus(req));
    }

    /** 验证不存在的校区会返回明确业务错误。 */
    @Test
    void shouldRejectMissingCampus() {
        when(campusMapper.selectById(99L)).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class, () -> campusService.getCampus(99L));

        assertEquals(CommonCode.CAMPUS_NOT_FOUND.getCode(), exception.getCode());
    }

    /** 验证存在班级、值班或宿舍楼引用的校区不能删除。 */
    @Test
    void shouldRejectDeletingReferencedCampus() {
        CampusEntity campus = new CampusEntity();
        campus.setId(1L);
        when(campusMapper.selectById(1L)).thenReturn(campus);
        when(campusMapper.countBusinessReferences(1L)).thenReturn(2L);

        BusinessException exception = assertThrows(
                BusinessException.class, () -> campusService.deleteCampus(1L));

        assertEquals(CommonCode.CAMPUS_IN_USE.getCode(), exception.getCode());
        verify(campusMapper, never()).deleteById(1L);
    }
}
