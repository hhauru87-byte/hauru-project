package com.lzh.mcp.models.users.service.impl;

import com.lzh.mcp.common.apires.CommonErrorCode;
import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.common.security.AdminJwtTokenService;
import com.lzh.mcp.models.mcp.mapper.McpUserPromptSelectionMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserResourceSelectionMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserTokenMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserToolSelectionMapper;
import com.lzh.mcp.models.mcp.pojo.entity.McpUserTokenEntity;
import com.lzh.mcp.models.rbac.mapper.McpUserRoleMapper;
import com.lzh.mcp.models.rbac.pojo.dto.CodeListReq;
import com.lzh.mcp.models.users.mapper.McpUserMapper;
import com.lzh.mcp.models.users.pojo.dto.LoginReq;
import com.lzh.mcp.models.users.pojo.dto.UserSaveReq;
import com.lzh.mcp.models.users.pojo.entity.McpUserEntity;
import com.lzh.mcp.models.users.pojo.vo.LoginRes;
import com.lzh.mcp.models.users.pojo.vo.UserRes;
import com.lzh.mcp.models.users.service.McpUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * MCP 用户业务实现类。
 *
 * @author lzh
 */
@Service
public class McpUserServiceImpl implements McpUserService {

    @Autowired
    private McpUserMapper userMapper;

    @Autowired
    private McpUserRoleMapper userRoleMapper;

    @Autowired
    private McpUserTokenMapper tokenMapper;

    @Autowired
    private McpUserToolSelectionMapper toolSelectionMapper;

    @Autowired
    private McpUserPromptSelectionMapper promptSelectionMapper;

    @Autowired
    private McpUserResourceSelectionMapper resourceSelectionMapper;

    @Autowired
    private AdminJwtTokenService adminJwtTokenService;

    @Autowired
    private AdminAccessService adminAccessService;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * 管理后台登录。
     *
     * @param req 登录请求
     * @return 登录响应
     */
    @Override
    public LoginRes login(LoginReq req) {
        // 1、根据用户名查询用户，用户不存在时直接返回账号密码错误。
        McpUserEntity user = userMapper.selectByUsername(req.getUsername());
        if (user == null) {
            BusinessException.of(401, "用户名或密码错误");
        }

        // 2、校验用户是否启用，禁用用户不能进入后台。
        if (!Integer.valueOf(1).equals(user.getIsEnabled())) {
            BusinessException.of(403, "当前用户已被禁用");
        }

        // 3、使用 BCrypt 校验密码，不能把明文密码保存到数据库。
        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            BusinessException.of(401, "用户名或密码错误");
        }

        // 4、生成后台 JWT，这个 Token 只给 admin-web 使用，不能用于 /mcp。
        String token = adminJwtTokenService.createToken(user.getId(), user.getUsername());

        // 5、组装前端登录响应。
        LoginRes res = new LoginRes();
        res.setToken(token);
        res.setUserId(user.getId());
        res.setUsername(user.getUsername());
        res.setDisplayName(user.getDisplayName());
        res.setRoleCodeList(userRoleMapper.selectRoleCodesByUserId(user.getId()));
        res.setSuperAdmin(adminAccessService.isSuperAdmin(user.getId()));
        return res;
    }

    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String encode = encoder.encode("123456");
        System.out.println("encode = " + encode);
    }


    /**
     * 查询用户列表。
     *
     * @return 用户列表
     */
    @Override
    public List<UserRes> listUsers() {
        adminAccessService.requireCurrentUserSuperAdmin();

        // 1、从数据库查询用户实体列表。
        List<McpUserEntity> entityList = userMapper.selectAll();

        // 2、把实体列表转换成前端响应列表。
        List<UserRes> resList = new ArrayList<UserRes>();
        for (McpUserEntity entity : entityList) {
            resList.add(convertToUserRes(entity));
        }
        return resList;
    }

    /**
     * 创建用户。
     *
     * @param req 用户保存请求
     * @return 用户响应
     */
    @Override
    public UserRes createUser(UserSaveReq req) {
        adminAccessService.requireCurrentUserSuperAdmin();

        // 1、校验用户名和密码。
        validateUserSaveReq(req, true);

        // 2、校验用户名不能重复。
        McpUserEntity oldUser = userMapper.selectByUsername(req.getUsername());
        if (oldUser != null) {
            BusinessException.of(400, "用户名已存在");
        }

        // 3、组装用户实体并保存。
        McpUserEntity entity = new McpUserEntity();
        entity.setUsername(req.getUsername().trim());
        // 对用户的密码进行加密操作
        entity.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        entity.setDisplayName(req.getDisplayName().trim());
        entity.setIsEnabled(req.getIsEnabled() == null ? 1 : req.getIsEnabled());
        userMapper.insert(entity);
        return convertToUserRes(userMapper.selectById(entity.getId()));
    }

    /**
     * 修改用户。
     *
     * @param id  用户ID
     * @param req 用户保存请求
     * @return 用户响应
     */
    @Override
    public UserRes updateUser(Long id, UserSaveReq req) {
        adminAccessService.requireCurrentUserSuperAdmin();

        // 校验ID不能为空 且 不能 <=0

        // 1、先确认用户存在。
        McpUserEntity oldUser = userMapper.selectById(id);
        if (oldUser == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }

        // 2、校验基本字段。
        validateUserSaveReq(req, false);

        // 3、如果修改用户名，需要校验用户名不能和别人重复。
        McpUserEntity sameUsernameUser = userMapper.selectByUsername(req.getUsername());
        if (sameUsernameUser != null && !sameUsernameUser.getId().equals(id)) {
            BusinessException.of(400, "用户名已存在");
        }

        // 4、组装更新实体。密码为空时保留旧密码。
        // 我们要把当前用户的所有字段全部进行更新 就得前端进行配合 在更新之前需要对用户的信息进行回显 密码可以为空
        // 因为前端做了回显 我们接收到的数据就是完整的数据 可以全部更新
        // 我们还有一种做法 就是 只更新不为空的字段 前端传递过来的更新字段 可能是一个 也可能是两个 其余都为空
        // 我们就得判断哪些不为空 然后更新那些不为空的就可以了
        McpUserEntity entity = new McpUserEntity();
        // 这个ID必须不能为空
        entity.setId(id);
        entity.setUsername(req.getUsername().trim());
        entity.setDisplayName(req.getDisplayName().trim());
        entity.setIsEnabled(req.getIsEnabled() == null ? 1 : req.getIsEnabled());
        // 密码如果为空 则使用旧密码
        if (req.getPassword() == null || req.getPassword().trim().isEmpty()) {
            // 在使用旧密码的时候 不能对就密码再次进行加密
            entity.setPasswordHash(oldUser.getPasswordHash());
        } else {
            // 如果是新密码 还是需要再次加密的
            entity.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        }
        userMapper.update(entity);
        return convertToUserRes(userMapper.selectById(id));
    }

    /**
     * 删除用户。
     *
     * @param id 用户ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        adminAccessService.requireCurrentUserSuperAdmin();

        // 1、确认用户存在，避免前端误删时看不到明确提示。
        McpUserEntity user = userMapper.selectById(id);
        if (user == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }

        // 2、先清理这个用户创建的所有 Token 选择关系和 Token 主表。
        List<McpUserTokenEntity> tokenList = tokenMapper.selectByUserId(id);
        for (McpUserTokenEntity token : tokenList) {
            toolSelectionMapper.deleteByTokenId(token.getId());
            promptSelectionMapper.deleteByTokenId(token.getId());
            resourceSelectionMapper.deleteByTokenId(token.getId());
            tokenMapper.deleteById(token.getId());
        }

        // 3、清理用户角色关系，再删除用户主表。
        userRoleMapper.deleteByUserId(id);
        userMapper.deleteById(id);
    }

    /**
     * 替换用户角色。
     *
     * @param userId 用户ID
     * @param req    角色编码列表请求
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceUserRoles(Long userId, CodeListReq req) {
        adminAccessService.requireCurrentUserSuperAdmin();

        // 校验 userId 不为空 且 >=0
        // 1、校验用户存在。
        McpUserEntity user = userMapper.selectById(userId);
        if (user == null) {
            BusinessException.of(CommonErrorCode.NOT_FOUND);
        }

        // 2、先删除旧角色关系。
        userRoleMapper.deleteByUserId(userId);

        // 3、再插入新角色关系，前端传空列表时表示清空角色。
        if (req == null || req.getCodes() == null) {
            return;
        }
        // 我们有两种做法 一种是在当前的Java的Service层做循环插入 一种是通过 MyBatis的 foreach 标签 一次性插入
        for (String roleCode : req.getCodes()) {
            if (roleCode != null && !roleCode.trim().isEmpty()) {
                userRoleMapper.insert(userId, roleCode.trim());
            }
        }
    }

    /**
     * 校验用户保存请求。
     *
     * @param req            用户保存请求
     * @param requirePassword 是否必须传密码
     */
    private void validateUserSaveReq(UserSaveReq req, boolean requirePassword) {
        if (req == null) {
            BusinessException.of(400, "用户请求不能为空");
        }
        if (req.getUsername() == null || req.getUsername().trim().isEmpty()) {
            BusinessException.of(400, "用户名不能为空");
        }
        if (req.getDisplayName() == null || req.getDisplayName().trim().isEmpty()) {
            BusinessException.of(400, "展示名称不能为空");
        }
        if (requirePassword && (req.getPassword() == null || req.getPassword().trim().isEmpty())) {
            BusinessException.of(400, "密码不能为空");
        }
    }

    /**
     * 把用户实体转换成用户响应。
     *
     * @param entity 用户实体
     * @return 用户响应
     */
    private UserRes convertToUserRes(McpUserEntity entity) {
        UserRes res = new UserRes();
        res.setId(entity.getId());
        res.setUsername(entity.getUsername());
        res.setDisplayName(entity.getDisplayName());
        res.setIsEnabled(entity.getIsEnabled());
        res.setCreateTime(entity.getCreateTime());
        res.setUpdateTime(entity.getUpdateTime());
        return res;
    }
}
