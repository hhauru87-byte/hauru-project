package com.lzh.models.campus.service;

import com.lzh.models.campus.pojo.vo.reqvo.CampusCreateReq;
import com.lzh.models.campus.pojo.vo.reqvo.CampusQueryReq;
import com.lzh.models.campus.pojo.vo.reqvo.CampusUpdateReq;
import com.lzh.models.campus.pojo.vo.resvo.CampusVo;
import com.lzh.models.users.pojo.vo.resvo.PageResult;

/**
 * 校区资料业务接口。
 */
public interface CampusService {

    /** 分页查询校区。 */
    PageResult<CampusVo> queryCampuses(CampusQueryReq query);

    /** 查询单个校区详情。 */
    CampusVo getCampus(Long id);

    /** 新增校区并返回主键。 */
    Long createCampus(CampusCreateReq req);

    /** 修改校区。 */
    void updateCampus(Long id, CampusUpdateReq req);

    /** 删除未被其它业务引用的校区。 */
    void deleteCampus(Long id);
}
