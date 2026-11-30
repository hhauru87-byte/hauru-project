package com.lzh.models.system;

import com.lzh.models.system.pojo.vo.reqvo.SysConfigCreateReq;
import com.lzh.models.system.pojo.vo.reqvo.SysConfigQueryReq;
import com.lzh.models.system.pojo.vo.reqvo.SysConfigUpdateReq;
import com.lzh.models.system.pojo.vo.resvo.SysConfigVo;
import com.lzh.models.system.service.SysConfigManageService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** 验证动态配置 Mapper 与 CRUD 能在当前开发库实际执行。 */
@SpringBootTest
@ActiveProfiles("dev")
class SysConfigManageServiceDataProbeTest {

    @Autowired
    private SysConfigManageService service;

    @Test
    void shouldReadExistingSystemConfigs() {
        SysConfigQueryReq query = new SysConfigQueryReq();
        query.setPageNum(1);
        query.setPageSize(10);
        PageResult<SysConfigVo> result = service.query(query);
        assertNotNull(result);
        assertFalse(result.getList().isEmpty(), "开发库应至少存在一条 sys_config 配置");
    }

    /** 新增、修改和删除都在测试事务内完成，结束后不会留下探测数据。 */
    @Test
    @Transactional
    void shouldCompleteRestfulCrudWithoutChangingSchema() {
        SysConfigCreateReq create = new SysConfigCreateReq();
        create.setConfigKey("test.config.probe." + System.nanoTime());
        create.setConfigValue("true");
        Long id = service.create(create);
        assertEquals("BOOLEAN", service.get(id).getValueType());

        SysConfigUpdateReq update = new SysConfigUpdateReq();
        update.setConfigValue("{\"enabled\":true}");
        service.update(id, update);
        assertEquals("JSON", service.get(id).getValueType());

        service.delete(id);
    }
}