package com.lzh.models.system.service;

import com.lzh.models.system.pojo.vo.reqvo.SysConfigCreateReq;
import com.lzh.models.system.pojo.vo.reqvo.SysConfigQueryReq;
import com.lzh.models.system.pojo.vo.reqvo.SysConfigUpdateReq;
import com.lzh.models.system.pojo.vo.resvo.SysConfigVo;
import com.lzh.models.users.pojo.vo.resvo.PageResult;

/** 动态配置管理业务。 */
public interface SysConfigManageService {
    PageResult<SysConfigVo> query(SysConfigQueryReq query);
    SysConfigVo get(Long id);
    Long create(SysConfigCreateReq req);
    void update(Long id, SysConfigUpdateReq req);
    void delete(Long id);
}
