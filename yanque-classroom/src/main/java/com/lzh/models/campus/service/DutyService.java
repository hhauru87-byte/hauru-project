package com.lzh.models.campus.service;

import com.lzh.models.campus.pojo.vo.reqvo.DailyDutySaveReq;
import com.lzh.models.campus.pojo.vo.reqvo.DutyQueryReq;
import com.lzh.models.campus.pojo.vo.reqvo.DutySaveReq;
import com.lzh.models.campus.pojo.vo.resvo.DailyDutyViewVo;
import com.lzh.models.campus.pojo.vo.resvo.DutyRecordVo;
import com.lzh.models.users.pojo.vo.resvo.PageResult;

import java.time.LocalDate;

/** 全局值班管理业务接口。 */
public interface DutyService {
    PageResult<DutyRecordVo> queryDuties(DutyQueryReq query);
    DutyRecordVo getDuty(Long id);
    Long createDuty(DutySaveReq req);
    void updateDuty(Long id, DutySaveReq req);
    void deleteDuty(Long id);
    DailyDutyViewVo getDailyDuties(LocalDate dutyDate);
    int saveDailyDuties(DailyDutySaveReq req);
}
