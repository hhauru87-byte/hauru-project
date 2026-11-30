package com.lzh.mcp.models.mcp.service.impl;

import com.lzh.mcp.common.apires.CommonErrorCode;
import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.mcp.mapper.McpDynamicToolMapper;
import com.lzh.mcp.models.mcp.mapper.McpPromptTemplateMapper;
import com.lzh.mcp.models.mcp.mapper.McpResourceMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserPromptSelectionMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserResourceSelectionMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserTokenMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserToolSelectionMapper;
import com.lzh.mcp.models.mcp.constant.McpToolNameConstant;
import com.lzh.mcp.models.mcp.pojo.dto.TokenPromptSelectionItemReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenPromptSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenResourceSelectionItemReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenResourceSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenToolSelectionItemReq;
import com.lzh.mcp.models.mcp.pojo.dto.TokenToolSelectionSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpDynamicToolEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpPromptTemplateEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpResourceEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpUserPromptSelectionEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpUserResourceSelectionEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpUserTokenEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpUserToolSelectionEntity;
import com.lzh.mcp.models.mcp.pojo.vo.McpTokenAuthInfo;
import com.lzh.mcp.models.mcp.pojo.vo.TokenCreatedRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenPromptSelectionRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenResourceSelectionRes;
import com.lzh.mcp.models.mcp.pojo.vo.TokenToolSelectionRes;
import com.lzh.mcp.models.mcp.pojo.vo.ToolOptionRes;
import com.lzh.mcp.models.mcp.service.McpTokenService;
import com.lzh.mcp.models.rbac.mapper.McpRolePromptMapper;
import com.lzh.mcp.models.rbac.mapper.McpRoleResourceMapper;
import com.lzh.mcp.models.rbac.mapper.McpRoleToolMapper;
import com.lzh.mcp.models.rbac.mapper.McpUserRoleMapper;
import com.lzh.mcp.models.users.mapper.McpUserMapper;
import com.lzh.mcp.models.users.pojo.entity.McpUserEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;

/**
 * MCP Token 业务实现类。
 *
 * @author lzh
 */
@Service
public class McpTokenServiceImpl implements McpTokenService {

    @Autowired
    private McpUserTokenMapper tokenMapper;

    @Autowired
    private McpUserToolSelectionMapper toolSelectionMapper;

    @Autowired
    private McpDynamicToolMapper dynamicToolMapper;

    @Autowired
    private McpPromptTemplateMapper promptTemplateMapper;

    @Autowired
    private McpResourceMapper resourceMapper;

    @Autowired
    private McpUserPromptSelectionMapper promptSelectionMapper;

    @Autowired
    private McpUserResourceSelectionMapper resourceSelectionMapper;

    @Autowired
    private McpUserMapper userMapper;

    @Autowired
    private McpUserRoleMapper userRoleMapper;

    @Autowired
    private McpRoleToolMapper roleToolMapper;

    @Autowired
    private McpRolePromptMapper rolePromptMapper;

    @Autowired
    private McpRoleResourceMapper roleResourceMapper;

    @Autowired
    private AdminAccessService adminAccessService;

    /**
     * 查询 Token 列表。
     *
     * @return Token 列表
     */
    @Override
    public List<TokenRes> listTokens() {
        List<McpUserTokenEntity> entityList = null;
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            entityList = tokenMapper.selectAll();
        } else {
            entityList = tokenMapper.selectByUserId(AdminAuthThreadLocal.getCurrentUserId());
        }
        List<TokenRes> resList = new ArrayList<TokenRes>();
        for (McpUserTokenEntity entity : entityList) {
            resList.add(convertToTokenRes(entity));
        }
        return resList;
    }

    /**
     * 创建 Token。
     *
     * @param req Token 保存请求
     * @return Token 创建响应
     */
    @Override
    public TokenCreatedRes createToken(TokenSaveReq req) {
        // 1、普通用户创建 Token 时先强制归属自己，再做参数校验。
        normalizeTokenUserId(req);
        validateTokenSaveReq(req);

        // 2、生成只展示一次的明文 Token。
        String rawToken = "mcp_" + randomToken();

        // 3、数据库只保存哈希和前缀，不保存完整明文。
        McpUserTokenEntity entity = new McpUserTokenEntity();
        entity.setUserId(req.getUserId());
        entity.setTokenName(req.getTokenName().trim());
        // TOKEN的原始的信息 不会存储到MySQL中 而是存储的是 Hash值 不可逆的
        entity.setTokenHash(sha256(rawToken));
        // TOKEN的展示信息 虽然我们不存储原始值 但是也要能够让用户看到TOKEN的一些片段 方便去和MCP客户端做一个区分
        entity.setTokenPrefix(rawToken.substring(0, 16) + "...");
        // 刚开始创建Token的时候 这个权限肯定是为空的 但是后面可以添加/配置权限
        // 所谓的权限 其实就是 Tools Prompts Resources 这些资源的访问名称
        entity.setPermissions(req.getPermissions() == null ? "[]" : req.getPermissions());
        // 设置过期时间
        entity.setExpireTime(req.getExpireTime());
        entity.setIsActive(req.getIsActive() == null ? 1 : req.getIsActive());
        tokenMapper.insert(entity);

        // 4、返回 Token 信息和明文 Token，前端只在弹窗中展示一次。
        TokenCreatedRes res = new TokenCreatedRes();
        // 生成的原始的TOKEN要返回给前端做一次展示
        res.setRawToken(rawToken);
        res.setToken(convertToTokenRes(tokenMapper.selectById(entity.getId())));
        return res;
    }

    /**
     * 修改 Token。
     *
     * @param id  Token ID
     * @param req Token 保存请求
     * @return Token 响应
     */
    @Override
    public TokenRes updateToken(Long id, TokenSaveReq req) {
        // 校验ID不能为空 同时 不能 <=0
        // 1、校验 Token 是否存在。
        McpUserTokenEntity oldToken = tokenMapper.selectById(id);
        if (oldToken == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }
        checkCanOperateToken(oldToken);

        // 2、普通用户修改 Token 时先强制归属自己，再做参数校验。
        normalizeTokenUserId(req);
        validateTokenSaveReq(req);

        // 3、只修改基础信息，不重新生成明文 Token。
        McpUserTokenEntity entity = new McpUserTokenEntity();
        entity.setId(id);
        entity.setUserId(req.getUserId());
        entity.setTokenName(req.getTokenName().trim());
        entity.setPermissions(req.getPermissions() == null ? "[]" : req.getPermissions());
        entity.setExpireTime(req.getExpireTime());
        entity.setIsActive(req.getIsActive() == null ? 1 : req.getIsActive());
        tokenMapper.update(entity);
        return convertToTokenRes(tokenMapper.selectById(id));
    }

    /**
     * 删除 Token。
     *
     * @param id Token ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteToken(Long id) {
        // 1、确认 Token 存在。
        McpUserTokenEntity token = tokenMapper.selectById(id);
        if (token == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }
        checkCanOperateToken(token);

        // 2、清理 Token 对能力的选择关系。
        toolSelectionMapper.deleteByTokenId(id);
        promptSelectionMapper.deleteByTokenId(id);
        resourceSelectionMapper.deleteByTokenId(id);

        // 3、删除 Token 主表。
        tokenMapper.deleteById(id);
    }

    /**
     * 删除当前用户自己的 Token。
     *
     * @param id            Token ID
     * @param currentUserId 当前登录用户 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOwnToken(Long id, Long currentUserId) {
        McpUserTokenEntity token = tokenMapper.selectById(id);
        if (token == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }
        if (currentUserId == null || token.getUserId() == null || !currentUserId.equals(token.getUserId())) {
            BusinessException.of(403, "只能删除自己的 Token");
        }
        deleteToken(id);
    }

    /**
     * 查询 Token 工具选择列表。
     *
     * @return Token 工具选择列表
     */
    @Override
    public List<TokenToolSelectionRes> listToolSelections() {
        // 我们把可以使用的Tool都查询出来 然后让用户进行选择绑定当前的Token
        List<McpUserToolSelectionEntity> entityList = toolSelectionMapper.selectAll();
        List<TokenToolSelectionRes> resList = new ArrayList<TokenToolSelectionRes>();
        for (McpUserToolSelectionEntity entity : entityList) {
            if (!canViewToken(entity.getTokenId())) {
                continue;
            }
            TokenToolSelectionRes res = new TokenToolSelectionRes();
            res.setId(entity.getId());
            res.setTokenId(entity.getTokenId());
            res.setToolName(entity.getToolName());
            res.setToolType(entity.getToolType());
            res.setEnabled(entity.getIsEnabled());
            resList.add(res);
        }
        return resList;
    }

    /**
     * 查询某个 Token 可以选择的工具列表。
     *
     * @param tokenId Token ID
     * @return 当前后台用户可以给这把 Token 选择的工具列表
     */
    @Override
    public List<ToolOptionRes> listSelectableTools(Long tokenId) {
        checkCanOperateToken(tokenId);

        // 1、普通用户只能从 Token 所属用户角色工具中选择，超级管理员可以从全部工具中选择。
        List<String> selectableToolNameList = listSelectableToolNamesByTokenId(tokenId);

        // 2、把可选择工具名转换成前端工具选项。
        List<ToolOptionRes> resList = new ArrayList<ToolOptionRes>();
        for (String toolName : selectableToolNameList) {
            ToolOptionRes res = buildBuiltinToolOption(toolName);
            if (res == null) {
                res = buildDynamicToolOption(toolName);
            }
            if (res != null) {
                resList.add(res);
            }
        }
        return resList;
    }

    /**
     * 查询 Token Prompt 选择列表。
     *
     * @return Token Prompt 选择列表
     */
    @Override
    public List<TokenPromptSelectionRes> listPromptSelections() {
        List<McpUserPromptSelectionEntity> entityList = promptSelectionMapper.selectAll();
        List<TokenPromptSelectionRes> resList = new ArrayList<TokenPromptSelectionRes>();
        for (McpUserPromptSelectionEntity entity : entityList) {
            if (!canViewToken(entity.getTokenId())) {
                continue;
            }
            TokenPromptSelectionRes res = new TokenPromptSelectionRes();
            res.setId(entity.getId());
            res.setTokenId(entity.getTokenId());
            res.setPromptName(entity.getPromptName());
            res.setEnabled(entity.getIsEnabled());
            resList.add(res);
        }
        return resList;
    }

    /**
     * 查询 Token Resource 选择列表。
     *
     * @return Token Resource 选择列表
     */
    @Override
    public List<TokenResourceSelectionRes> listResourceSelections() {
        List<McpUserResourceSelectionEntity> entityList = resourceSelectionMapper.selectAll();
        List<TokenResourceSelectionRes> resList = new ArrayList<TokenResourceSelectionRes>();
        for (McpUserResourceSelectionEntity entity : entityList) {
            if (!canViewToken(entity.getTokenId())) {
                continue;
            }
            TokenResourceSelectionRes res = new TokenResourceSelectionRes();
            res.setId(entity.getId());
            res.setTokenId(entity.getTokenId());
            res.setResourceUri(entity.getResourceUri());
            res.setEnabled(entity.getIsEnabled());
            resList.add(res);
        }
        return resList;
    }

    /**
     * 替换 Token 工具选择。
     *
     * @param tokenId Token ID
     * @param req     工具选择保存请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceToolSelections(Long tokenId, TokenToolSelectionSaveReq req) {
        checkCanOperateToken(tokenId);

        // 校验TokenID 不能为空 而且应该是 >= 0
        // 我们还要检查这个TOKEN的状态 是否是禁用的
        // 我们还要检查这个TOKEN的过期时间 是否已经过期了
        List<String> selectableToolNameList = listSelectableToolNamesByTokenId(tokenId);
        // 清除之前的绑定 Token和工具之间的绑定关系
        toolSelectionMapper.deleteByTokenId(tokenId);
        if (req == null || req.getTools() == null) {
            return;
        }
        for (TokenToolSelectionItemReq item : req.getTools()) {
            if (item != null && item.getToolName() != null && !item.getToolName().trim().isEmpty()) {
                String toolName = item.getToolName().trim();
                if (!containsString(selectableToolNameList, toolName)) {
                    BusinessException.of(403, "当前登录用户不能给这把 Token 选择该工具");
                }
                Integer enabled = item.getEnabled() == null ? 1 : item.getEnabled();
                String toolType = item.getToolType() == null ? "BUILTIN" : item.getToolType();
                // 循环的插入到 TOKEN和Tool的中间表
                toolSelectionMapper.insert(tokenId, toolName, toolType, enabled);
            }
        }
    }

    /**
     * 替换 Token Prompt 选择。
     *
     * @param tokenId Token ID
     * @param req     Prompt 选择保存请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replacePromptSelections(Long tokenId, TokenPromptSelectionSaveReq req) {
        checkCanOperateToken(tokenId);

        // 1、普通用户只能从 Token 所属用户角色 Prompt 中选择，超级管理员可以选择全部已上线 Prompt。
        List<String> selectablePromptNameList = listSelectablePromptNamesByTokenId(tokenId);

        // 2、清除旧选择。
        promptSelectionMapper.deleteByTokenId(tokenId);
        if (req == null || req.getPrompts() == null) {
            return;
        }

        // 3、保存新选择。
        for (TokenPromptSelectionItemReq item : req.getPrompts()) {
            if (item != null && item.getPromptName() != null && !item.getPromptName().trim().isEmpty()) {
                String promptName = item.getPromptName().trim();
                if (!containsString(selectablePromptNameList, promptName)) {
                    BusinessException.of(403, "当前登录用户不能给这把 Token 选择该 Prompt");
                }
                Integer enabled = item.getEnabled() == null ? 1 : item.getEnabled();
                promptSelectionMapper.insert(tokenId, promptName, enabled);
            }
        }
    }

    /**
     * 替换 Token Resource 选择。
     *
     * @param tokenId Token ID
     * @param req     Resource 选择保存请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceResourceSelections(Long tokenId, TokenResourceSelectionSaveReq req) {
        checkCanOperateToken(tokenId);

        // 1、普通用户只能从 Token 所属用户角色 Resource 中选择，超级管理员可以选择全部已上线 Resource。
        List<String> selectableResourceUriList = listSelectableResourceUrisByTokenId(tokenId);

        // 2、清除旧选择。
        resourceSelectionMapper.deleteByTokenId(tokenId);
        if (req == null || req.getResources() == null) {
            return;
        }

        // 3、保存新选择。
        for (TokenResourceSelectionItemReq item : req.getResources()) {
            if (item != null && item.getResourceUri() != null && !item.getResourceUri().trim().isEmpty()) {
                String resourceUri = item.getResourceUri().trim();
                if (!containsString(selectableResourceUriList, resourceUri)) {
                    BusinessException.of(403, "当前登录用户不能给这把 Token 选择该 Resource");
                }
                Integer enabled = item.getEnabled() == null ? 1 : item.getEnabled();
                resourceSelectionMapper.insert(tokenId, resourceUri, enabled);
            }
        }
    }

    /**
     * 校验 MCP Token。
     *
     * @param rawToken 明文 MCP Token
     * @param clientIp 客户端 IP
     * @return Token 鉴权信息，校验失败返回 null
     */
    @Override
    public McpTokenAuthInfo validateMcpToken(String rawToken, String clientIp) {
        // 1、根据明文 Token 的哈希查询数据库。
        // rawToken 是TOKEN的明文 也就是有MCP客户端传递过来的
        if (rawToken == null || rawToken.trim().isEmpty()) {
            return null;
        }
        // 把原始的TOKEN通过sha256哈希算法重新进行计算 然后去数据库中进行比对查询
        McpUserTokenEntity token = tokenMapper.selectByTokenHash(sha256(rawToken.trim()));
        if (token == null) {
            return null;
        }

        // 2、校验 Token 状态和过期时间。
        if (!Integer.valueOf(1).equals(token.getIsActive())) {
            return null;
        }
        if (token.getExpireTime() != null && token.getExpireTime().before(new Date())) {
            return null;
        }

        // 3、校验 Token 所属用户。
        // 当前的Token仅仅只是一个普通的随机的字符串 不包含用户的信息
        // 我们只需要校验这个Token所属的用户是否存在
        McpUserEntity user = userMapper.selectById(token.getUserId());
        if (user == null || !Integer.valueOf(1).equals(user.getIsEnabled())) {
            return null;
        }

        // 4、读取用户角色，后续审计和上下文展示会使用角色信息。
        // 先根据当前登录的用户ID 去查询用户对应的角色的权限
        List<String> roleCodeList = userRoleMapper.selectRoleCodesByUserId(user.getId());
        // 5、读取当前 Token 自己选择的能力。
        List<String> selectedToolList = toolSelectionMapper.selectEnabledToolNamesByTokenId(token.getId());
        List<String> selectedPromptList = promptSelectionMapper.selectEnabledPromptNamesByTokenId(token.getId());
        List<String> selectedResourceList = resourceSelectionMapper.selectEnabledResourceUrisByTokenId(token.getId());

        // 6、工具权限以 Token 已选择的工具为准，不再和用户角色工具做二次交集。
        McpTokenAuthInfo authInfo = new McpTokenAuthInfo();
        // Token对应的用户ID
        authInfo.setUserId(user.getId());
        // Token对应的TokenID
        authInfo.setTokenId(token.getId());
        // Token对应的用户的名称
        authInfo.setUsername(user.getUsername());
        // Token对应的用户的角色列表 一个用户可能对应多个Token
        authInfo.setRoleCodeList(roleCodeList);
        // Token已经在后台配置阶段完成权限控制，运行时直接使用Token自身选择的工具列表
        authInfo.setAllowedToolList(selectedToolList);
        authInfo.setAllowedPromptList(selectedPromptList);
        authInfo.setAllowedResourceList(selectedResourceList);

        // 7、更新最后使用时间和 IP，便于后台排查问题。
        tokenMapper.updateLastUsed(token.getId(), new Date(), clientIp);
        return authInfo;
    }

    /**
     * 判断某个 Token 是否已选择工具。
     *
     * @param tokenId  Token ID
     * @param toolName 工具名
     * @return 是否已选择
     */
    @Override
    public boolean isToolSelected(Long tokenId, String toolName) {
        Integer count = toolSelectionMapper.countEnabledByTokenIdAndToolName(tokenId, toolName);
        return count != null && count > 0;
    }

    /**
     * 校验 Token 保存请求。
     *
     * @param req Token 保存请求
     */
    private void validateTokenSaveReq(TokenSaveReq req) {
        if (req == null) {
            BusinessException.of(400, "Token 请求不能为空");
        }
        if (req.getUserId() == null) {
            BusinessException.of(400, "Token 必须选择所属用户");
        }
        if (req.getTokenName() == null || req.getTokenName().trim().isEmpty()) {
            BusinessException.of(400, "Token 名称不能为空");
        }
    }

    /**
     * 校验 Token 存在。
     *
     * @param tokenId Token ID
     */
    private void checkTokenExists(Long tokenId) {
        McpUserTokenEntity token = tokenMapper.selectById(tokenId);
        if (token == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }
    }

    /**
     * 普通用户创建或修改 Token 时强制归属自己，超级管理员可以选择归属用户。
     *
     * @param req Token 保存请求
     */
    private void normalizeTokenUserId(TokenSaveReq req) {
        if (req == null) {
            return;
        }
        if (!adminAccessService.isCurrentUserSuperAdmin()) {
            req.setUserId(AdminAuthThreadLocal.getCurrentUserId());
        }
    }

    /**
     * 校验当前后台用户是否可以操作指定 Token。
     *
     * @param tokenId Token ID
     */
    private void checkCanOperateToken(Long tokenId) {
        McpUserTokenEntity token = tokenMapper.selectById(tokenId);
        if (token == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }
        checkCanOperateToken(token);
    }

    /**
     * 校验当前后台用户是否可以操作指定 Token。
     *
     * @param token Token 实体
     */
    private void checkCanOperateToken(McpUserTokenEntity token) {
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            return;
        }
        Long currentUserId = AdminAuthThreadLocal.getCurrentUserId();
        if (currentUserId == null || token.getUserId() == null || !currentUserId.equals(token.getUserId())) {
            BusinessException.of(403, "只能操作自己的 Token");
        }
    }

    /**
     * 判断当前后台用户是否可以查看指定 Token 的选择关系。
     *
     * @param tokenId Token ID
     * @return 是否可以查看
     */
    private boolean canViewToken(Long tokenId) {
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            return true;
        }
        McpUserTokenEntity token = tokenMapper.selectById(tokenId);
        Long currentUserId = AdminAuthThreadLocal.getCurrentUserId();
        return token != null && currentUserId != null && currentUserId.equals(token.getUserId());
    }

    /**
     * 查询当前后台用户可以给指定 Token 选择的工具名列表。
     *
     * @param tokenId Token ID
     * @return 可选择工具名列表
     */
    private List<String> listSelectableToolNamesByTokenId(Long tokenId) {
        checkTokenExists(tokenId);
        if (isCurrentAdminSuperAdmin()) {
            return listAllToolNames();
        }
        return listRoleToolNamesByTokenId(tokenId);
    }

    /**
     * 判断当前后台登录用户是否为超级管理员。
     *
     * @return 是否为超级管理员
     */
    private boolean isCurrentAdminSuperAdmin() {
        Long currentUserId = AdminAuthThreadLocal.getCurrentUserId();
        if (currentUserId == null) {
            return false;
        }
        List<String> roleCodeList = userRoleMapper.selectRoleCodesByUserId(currentUserId);
        return containsString(roleCodeList, "ADMIN");
    }

    /**
     * 查询系统中全部可配置工具名。
     *
     * @return 全部可配置工具名列表
     */
    private List<String> listAllToolNames() {
        List<String> list = new ArrayList<String>();
        list.add("hello");
        list.add("current_time");
        list.add("system_info");
        list.add("calculate");
        list.add("create_request_config");
        list.add("list_request_configs");
        list.add("create_dynamic_tool");
        list.add("list_dynamic_tools");
        list.add("update_dynamic_tool_script");
        list.add("create_prompt");
        list.add("render_prompt");
        list.add("create_resource");
        list.add("create_skill");
        list.add("get_skill");
        list.add(McpToolNameConstant.LIST_DATA_SOURCES);
        list.add(McpToolNameConstant.QUERY_DATA_SOURCE);

        List<McpDynamicToolEntity> dynamicToolList = dynamicToolMapper.selectBasicEnabledList();
        for (McpDynamicToolEntity entity : dynamicToolList) {
            if (entity != null && entity.getToolName() != null && !containsString(list, entity.getToolName())) {
                list.add(entity.getToolName());
            }
        }
        return list;
    }

    /**
     * 查询 Token 所属用户角色拥有的工具名列表。
     *
     * @param tokenId Token ID
     * @return 角色拥有的工具名列表
     */
    private List<String> listRoleToolNamesByTokenId(Long tokenId) {
        McpUserTokenEntity token = tokenMapper.selectById(tokenId);
        if (token == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }
        McpUserEntity user = userMapper.selectById(token.getUserId());
        if (user == null || !Integer.valueOf(1).equals(user.getIsEnabled())) {
            BusinessException.of(400, "Token 所属用户不存在或已禁用");
        }

        List<String> roleCodeList = userRoleMapper.selectRoleCodesByUserId(user.getId());
        if (roleCodeList == null || roleCodeList.isEmpty()) {
            return new ArrayList<String>();
        }
        return roleToolMapper.selectToolNamesByRoleCodes(roleCodeList);
    }

    /**
     * 查询当前后台用户可以给指定 Token 选择的 Prompt 名称。
     *
     * @param tokenId Token ID
     * @return 可选择 Prompt 名称列表
     */
    private List<String> listSelectablePromptNamesByTokenId(Long tokenId) {
        checkTokenExists(tokenId);
        if (isCurrentAdminSuperAdmin()) {
            return listAllPromptNames();
        }
        return listRolePromptNamesByTokenId(tokenId);
    }

    /**
     * 查询当前后台用户可以给指定 Token 选择的 Resource URI。
     *
     * @param tokenId Token ID
     * @return 可选择 Resource URI 列表
     */
    private List<String> listSelectableResourceUrisByTokenId(Long tokenId) {
        checkTokenExists(tokenId);
        if (isCurrentAdminSuperAdmin()) {
            return listAllResourceUris();
        }
        return listRoleResourceUrisByTokenId(tokenId);
    }

    /**
     * 查询所有已上线 Prompt 名称。
     *
     * @return Prompt 名称列表
     */
    private List<String> listAllPromptNames() {
        List<McpPromptTemplateEntity> promptList = promptTemplateMapper.selectPublishedList();
        List<String> list = new ArrayList<String>();
        for (McpPromptTemplateEntity entity : promptList) {
            if (entity != null && entity.getPromptName() != null) {
                list.add(entity.getPromptName());
            }
        }
        return list;
    }

    /**
     * 查询所有已上线 Resource URI。
     *
     * @return Resource URI 列表
     */
    private List<String> listAllResourceUris() {
        List<McpResourceEntity> resourceList = resourceMapper.selectPublishedList();
        List<String> list = new ArrayList<String>();
        for (McpResourceEntity entity : resourceList) {
            if (entity != null && entity.getResourceUri() != null) {
                list.add(entity.getResourceUri());
            }
        }
        return list;
    }

    /**
     * 查询 Token 所属用户角色拥有的 Prompt 名称。
     *
     * @param tokenId Token ID
     * @return Prompt 名称列表
     */
    private List<String> listRolePromptNamesByTokenId(Long tokenId) {
        McpUserTokenEntity token = tokenMapper.selectById(tokenId);
        if (token == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }
        List<String> roleCodeList = userRoleMapper.selectRoleCodesByUserId(token.getUserId());
        if (roleCodeList == null || roleCodeList.isEmpty()) {
            return new ArrayList<String>();
        }
        return rolePromptMapper.selectPromptNamesByRoleCodes(roleCodeList);
    }

    /**
     * 查询 Token 所属用户角色拥有的 Resource URI。
     *
     * @param tokenId Token ID
     * @return Resource URI 列表
     */
    private List<String> listRoleResourceUrisByTokenId(Long tokenId) {
        McpUserTokenEntity token = tokenMapper.selectById(tokenId);
        if (token == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }
        List<String> roleCodeList = userRoleMapper.selectRoleCodesByUserId(token.getUserId());
        if (roleCodeList == null || roleCodeList.isEmpty()) {
            return new ArrayList<String>();
        }
        return roleResourceMapper.selectResourceUrisByRoleCodes(roleCodeList);
    }

    /**
     * 构建内置工具选项。
     *
     * @param toolName 工具名
     * @return 内置工具选项，不是内置工具时返回 null
     */
    private ToolOptionRes buildBuiltinToolOption(String toolName) {
        String description = null;
        if ("hello".equals(toolName)) {
            description = "问候工具";
        } else if ("current_time".equals(toolName)) {
            description = "当前时间";
        } else if ("system_info".equals(toolName)) {
            description = "系统信息";
        } else if ("calculate".equals(toolName)) {
            description = "数学计算";
        } else if ("create_request_config".equals(toolName)) {
            description = "创建 API 请求配置";
        } else if ("list_request_configs".equals(toolName)) {
            description = "查询 API 请求配置";
        } else if ("create_dynamic_tool".equals(toolName)) {
            description = "创建动态 Tool 草稿";
        } else if ("list_dynamic_tools".equals(toolName)) {
            description = "查询动态 Tool";
        } else if ("update_dynamic_tool_script".equals(toolName)) {
            description = "更新动态 Tool 脚本";
        } else if ("create_prompt".equals(toolName)) {
            description = "创建 MCP Prompt 模板";
        } else if ("render_prompt".equals(toolName)) {
            description = "渲染 MCP Prompt";
        } else if ("create_resource".equals(toolName)) {
            description = "创建 Markdown Resource";
        } else if ("create_skill".equals(toolName)) {
            description = "创建 Bear Skill";
        } else if ("get_skill".equals(toolName)) {
            description = "读取 Bear Skill";
        } else if (McpToolNameConstant.LIST_DATA_SOURCES.equals(toolName)) {
            description = "查询已发布数据源";
        } else if (McpToolNameConstant.QUERY_DATA_SOURCE.equals(toolName)) {
            description = "执行只读 SQL 查询";
        }

        if (description == null) {
            return null;
        }

        ToolOptionRes res = new ToolOptionRes();
        res.setToolName(toolName);
        res.setToolType("BUILTIN");
        res.setDescription(description);
        res.setInputSchema("{\"type\":\"object\"}");
        return res;
    }

    /**
     * 构建动态工具选项。
     *
     * @param toolName 工具名
     * @return 动态工具选项，工具不存在或未启用时返回 null
     */
    private ToolOptionRes buildDynamicToolOption(String toolName) {
        McpDynamicToolEntity entity = dynamicToolMapper.selectBasicEnabledByToolName(toolName);
        if (entity == null) {
            return null;
        }

        ToolOptionRes res = new ToolOptionRes();
        res.setToolName(entity.getToolName());
        res.setToolType("DYNAMIC");
        res.setDescription(entity.getToolDescription());
        res.setInputSchema(entity.getInputSchema());
        return res;
    }

    /**
     * 判断字符串列表中是否包含指定值。
     *
     * @param list  字符串列表
     * @param value 指定值
     * @return 是否包含
     */
    private boolean containsString(List<String> list, String value) {
        if (list == null || value == null) {
            return false;
        }
        for (String item : list) {
            if (value.equals(item)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 把 Token 实体转换成前端响应。
     *
     * @param entity Token 实体
     * @return Token 响应
     */
    private TokenRes convertToTokenRes(McpUserTokenEntity entity) {
        TokenRes res = new TokenRes();
        res.setId(entity.getId());
        res.setUserId(entity.getUserId());
        res.setTokenName(entity.getTokenName());
        res.setTokenPrefix(entity.getTokenPrefix());
        res.setPermissions(entity.getPermissions());
        res.setExpireTime(entity.getExpireTime());
        res.setLastUsedTime(entity.getLastUsedTime());
        res.setLastUsedIp(entity.getLastUsedIp());
        res.setIsActive(entity.getIsActive());
        res.setCreateTime(entity.getCreateTime());
        return res;
    }

    /**
     * 计算两个字符串列表的交集。
     *
     * @param firstList  第一个列表
     * @param secondList 第二个列表
     * @return 交集列表
     */
    private List<String> intersect(List<String> firstList, List<String> secondList) {
        List<String> result = new ArrayList<String>();
        if (firstList == null || secondList == null) {
            return result;
        }
        for (String first : firstList) {
            for (String second : secondList) {
                if (first != null && first.equals(second) && !result.contains(first)) {
                    result.add(first);
                }
            }
        }
        return result;
    }

    /**
     * 生成随机 Token 后缀。
     *
     * @return 随机字符串
     */
    private String randomToken() {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * 计算 SHA-256 哈希。
     *
     * @param value 原始字符串
     * @return 哈希字符串
     */
    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception exception) {
            throw new IllegalStateException("计算 Token 哈希失败", exception);
        }
    }
}
