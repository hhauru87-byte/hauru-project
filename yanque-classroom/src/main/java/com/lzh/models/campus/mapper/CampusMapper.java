package com.lzh.models.campus.mapper;

import com.lzh.models.campus.pojo.entity.CampusEntity;
import com.lzh.models.campus.pojo.vo.reqvo.CampusQueryReq;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 校区 Mapper，对应 {@code mapper/campus/CampusMapper.xml}。
 */
public interface CampusMapper {

    /** 统计符合筛选条件的校区数量。 */
    long countByCondition(@Param("query") CampusQueryReq query);

    /** 分页查询校区。 */
    List<CampusEntity> selectByCondition(@Param("query") CampusQueryReq query,
                                         @Param("offset") int offset,
                                         @Param("pageSize") int pageSize);

    /** 根据主键查询校区。 */
    CampusEntity selectById(@Param("id") Long id);

    /** 新增校区并回填数据库生成的 ID。 */
    int insert(CampusEntity campus);

    /** 根据 ID 动态更新非 null 字段。 */
    int updateById(CampusEntity campus);

    /** 根据 ID 删除校区。 */
    int deleteById(@Param("id") Long id);

    /**
     * 统计班级、值班和宿舍楼等业务数据对校区的引用数量。
     */
    long countBusinessReferences(@Param("campusId") Long campusId);
}
