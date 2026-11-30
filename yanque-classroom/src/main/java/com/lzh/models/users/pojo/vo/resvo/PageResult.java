package com.lzh.models.users.pojo.vo.resvo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 通用分页响应。
 *
 * @param <T> 列表中每条数据的类型
 */
@Data
@AllArgsConstructor
public class PageResult<T> {

    /** 当前页码。 */
    private Integer pageNum;

    /** 每页数量。 */
    private Integer pageSize;

    /** 满足查询条件的总记录数。 */
    private Long total;

    /** 当前页的数据。 */
    private List<T> list;
}
