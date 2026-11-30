package com.lzh.mcp.models.rbac.pojo.dto;

import lombok.Data;

import java.util.List;

/**
 * 编码列表保存请求。
 *
 * @author lzh
 */
@Data
public class CodeListReq {

    private List<String> codes;
}
