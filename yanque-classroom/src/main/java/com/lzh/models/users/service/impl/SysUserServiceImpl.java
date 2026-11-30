package com.lzh.models.users.service.impl;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.RedisUtil;
import com.lzh.models.system.service.UserAccessService;
import com.lzh.models.users.mapper.SysUserMapper;
import com.lzh.models.users.pojo.entity.SysUserEntity;
import com.lzh.models.users.pojo.vo.reqvo.LoginReq;
import com.lzh.models.users.pojo.vo.reqvo.SysUserCreateReq;
import com.lzh.models.users.pojo.vo.reqvo.SysUserQueryReq;
import com.lzh.models.users.pojo.vo.reqvo.SysUserUpdateReq;
import com.lzh.models.users.pojo.vo.resvo.LoginRes;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import com.lzh.models.users.pojo.vo.resvo.SysUserVo;
import com.lzh.models.users.service.SysUserService;
import cn.hutool.core.util.IdUtil;
import cn.hutool.jwt.JWTUtil;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import static com.lzh.comon.apires.AuthErrorCode.PASSWORD_ERROR;
import static com.lzh.comon.apires.AuthErrorCode.USERNAME_NOT_EXIST;
import static com.lzh.comon.constants.JwtConstants.JWT_SECRET;
import static com.lzh.comon.constants.JwtConstants.JWT_TOKEN_KEY_PREFIX;
import static com.lzh.comon.constants.JwtConstants.SIGN_SECRET_KEY_PREFIX;

/**
 * 系统用户业务实现：完成登录认证以及用户的增、删、改、查。
 */
@Service
public class SysUserServiceImpl implements SysUserService {

    /** Token 和签名密钥的有效期：7 天。 */
    private static final long TOKEN_EXPIRE_MILLIS = 1000L * 60 * 60 * 24 * 7;
    private static final Duration TOKEN_EXPIRE = Duration.ofMillis(TOKEN_EXPIRE_MILLIS);

    /** 用安全随机数生成不可预测的请求签名密钥。 */
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /** 数据库中表示用户可正常使用的默认状态。 */
    private static final String STATUS_ACTIVE = "ACTIVE";

    /** 访问 sys_user 表。 */
    @Resource
    private SysUserMapper sysUserMapper;

    /** 保存和读取登录 Token、签名密钥。 */
    @Resource
    private RedisUtil redisUtil;

    /** 用户资料变化后清理对应的权限缓存。 */
    @Resource
    private UserAccessService userAccessService;

    /**
     * 执行登录流程：查询用户、校验状态和密码、生成凭证并写入 Redis。
     *
     * @param req 登录用户名和密码
     * @return 登录凭证
     */
    @Override
    public LoginRes login(LoginReq req) {
        // 1. 根据用户名查询数据库中的用户。
        SysUserEntity user = sysUserMapper.selectByUsername(req.getUsername());

        // 2. 用户不存在或不是启用状态时，统一返回账号或密码错误。
        if (user == null || !STATUS_ACTIVE.equals(user.getStatus())) {
            throw BusinessException.of(USERNAME_NOT_EXIST);
        }

        // 3. 校验密码。当前参考项目采用明文比较，正式环境应改为密码哈希校验。
        if (!user.getPassword().equals(req.getPassword())) {
            throw BusinessException.of(PASSWORD_ERROR);
        }

        // 4. 生成 JWT 和请求签名密钥。
        String token = createToken(user);
        String signSecret = createSignSecret();

        // 5. 保存登录状态，并设置过期时间。
        redisUtil.set(JWT_TOKEN_KEY_PREFIX + user.getId(), token, TOKEN_EXPIRE);
        redisUtil.set(SIGN_SECRET_KEY_PREFIX + user.getId(), signSecret, TOKEN_EXPIRE);

        // 6. 封装登录结果。
        LoginRes loginRes = new LoginRes();
        loginRes.setToken(token);
        loginRes.setSignSecret(signSecret);
        return loginRes;
    }

    /**
     * 执行用户分页查询：先统计总数，再查询当前页并转换为安全的响应对象。
     *
     * @param query 分页参数和筛选条件
     * @return 当前页数据及总记录数
     */
    @Override
    public PageResult<SysUserVo> querySystemUserPage(SysUserQueryReq query) {
        // 先统计总数；没有数据时不再执行分页明细查询。
        long total = sysUserMapper.countSystemUsersByCondition(query);
        if (total == 0) {
            return new PageResult<>(query.getPageNum(), query.getPageSize(), 0L, List.of());
        }

        // offset = (pageNum - 1) * pageSize，由请求对象统一计算。
        List<SysUserVo> list = sysUserMapper
                .selectSystemUsersByCondition(query, query.getOffset(), query.getPageSize())
                .stream()
                .map(this::toVo)
                .toList();

        return new PageResult<>(query.getPageNum(), query.getPageSize(), total, list);
    }

    /**
     * 查询用户详情；用户不存在时抛出业务异常。
     *
     * @param id 用户 ID
     * @return 不包含密码的用户详情
     */
    @Override
    public SysUserVo getByUid(Long id) {
        SysUserVo user = toVo(getRequiredUser(id));
        user.setRoleIds(sysUserMapper.selectRoleIdsByUserId(id));
        return user;
    }

    /**
     * 新增用户：校验用户名唯一性，补充默认状态后写入数据库。
     *
     * @param req 新用户资料
     * @return 数据库生成的用户 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addSystemUser(SysUserCreateReq req) {
        // 用户名是登录标识，新增前必须保证唯一。
        if (sysUserMapper.selectByUsername(req.getUsername()) != null) {
            throw BusinessException.of(CommonCode.USERNAME_ALREADY_EXISTS);
        }

        SysUserEntity user = new SysUserEntity();
        BeanUtils.copyProperties(req, user);

        // 前端未提供状态时，新用户默认启用。
        if (!StringUtils.hasText(user.getStatus())) {
            user.setStatus(STATUS_ACTIVE);
        }

        int affectedRows = sysUserMapper.insertSystemUser(user);
        if (affectedRows != 1) {
            throw BusinessException.of(CommonCode.USER_OPERATION_FAILED, "新增用户失败");
        }

        // 创建用户和初始角色关系处于同一事务，避免出现账号创建成功但角色保存失败。
        if (req.getRoleIds() != null) {
            replaceUserRoles(user.getId(), req.getRoleIds());
        }
        return user.getId();
    }

    /**
     * 修改用户：只更新请求中传入的字段，并检查新用户名是否重复。
     *
     * @param id 要修改的用户 ID
     * @param req 需要更新的字段
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void modifySystemUser(Long id, SysUserUpdateReq req) {
        // 确认用户存在，同时避免无字段请求只更新时间。
        getRequiredUser(id);
        if (!req.hasAnyField()) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, "至少传入一个需要修改的字段");
        }

        // 修改用户名时，也要校验新用户名是否被其他用户占用。
        if (req.getUsername() != null) {
            SysUserEntity sameNameUser = sysUserMapper.selectByUsername(req.getUsername());
            if (sameNameUser != null && !id.equals(sameNameUser.getId())) {
                throw BusinessException.of(CommonCode.USERNAME_ALREADY_EXISTS);
            }
        }

        SysUserEntity user = new SysUserEntity();
        user.setId(id);
        BeanUtils.copyProperties(req, user);

        int affectedRows = sysUserMapper.updateSystemUserById(user);
        if (affectedRows != 1) {
            throw BusinessException.of(CommonCode.USER_OPERATION_FAILED, "修改用户失败");
        }

        if (req.getRoleIds() != null) {
            replaceUserRoles(id, req.getRoleIds());
        }

        // 用户启停状态或角色变化都会影响鉴权结果，修改后必须清理旧权限快照。
        userAccessService.evictUserAccessCache(id);
    }

    /**
     * 删除用户，并清理 Redis 中保存的 Token 和签名密钥。
     *
     * @param id 要删除的用户 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeSystemUser(Long id) {
        // 先确认用户存在，使“不存在”和“删除失败”能够返回不同错误。
        getRequiredUser(id);

        // 先删除关系表记录，兼容数据库未配置级联删除的场景。
        sysUserMapper.deleteUserRoles(id);
        int affectedRows = sysUserMapper.deleteSystemUserById(id);
        if (affectedRows != 1) {
            throw BusinessException.of(CommonCode.USER_OPERATION_FAILED, "删除用户失败");
        }

        // 删除用户后，立即使该用户已有的 Token 和签名密钥失效。
        redisUtil.delete(JWT_TOKEN_KEY_PREFIX + id);
        redisUtil.delete(SIGN_SECRET_KEY_PREFIX + id);
        userAccessService.evictUserAccessCache(id);
    }

    /** 查询用户当前拥有的角色，供 RESTful 子资源接口独立回显。 */
    @Override
    public List<Long> getUserRoleIds(Long id) {
        getRequiredUser(id);
        return sysUserMapper.selectRoleIdsByUserId(id);
    }

    /** 独立保存用户角色，并在事务完成后使旧权限快照失效。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignUserRoles(Long id, List<Long> roleIds) {
        getRequiredUser(id);
        replaceUserRoles(id, roleIds);
        userAccessService.evictUserAccessCache(id);
    }

    /**
     * 用请求中的完整集合替换角色关系；空集合代表清空角色。
     */
    private void replaceUserRoles(Long userId, List<Long> requestedRoleIds) {
        List<Long> roleIds = normalizeIds(requestedRoleIds, "角色ID必须大于0");
        if (!roleIds.isEmpty() && sysUserMapper.countRolesByIds(roleIds) != roleIds.size()) {
            throw BusinessException.of(CommonCode.ROLE_NOT_FOUND, "包含不存在的角色，无法分配");
        }

        sysUserMapper.deleteUserRoles(userId);
        if (!roleIds.isEmpty() && sysUserMapper.insertUserRoles(userId, roleIds) != roleIds.size()) {
            throw BusinessException.of(CommonCode.USER_OPERATION_FAILED, "用户角色保存失败");
        }
    }

    /** 去重并校验关系 ID，避免联合唯一键冲突和非法主键。 */
    private List<Long> normalizeIds(List<Long> ids, String errorMessage) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        if (ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw BusinessException.of(CommonCode.PARAM_ERROR, errorMessage);
        }
        return new ArrayList<>(new LinkedHashSet<>(ids));
    }

    /**
     * 查询必须存在的用户；不存在时抛出统一业务异常。
     */
    private SysUserEntity getRequiredUser(Long id) {
        SysUserEntity user = sysUserMapper.selectByUserId(id);
        if (user == null) {
            throw BusinessException.of(CommonCode.USER_DETAIL_NOT_FOUND);
        }
        return user;
    }

    /**
     * 将数据库实体转换为对外响应对象，并清空密码。
     */
    private SysUserVo toVo(SysUserEntity user) {
        SysUserVo userVo = new SysUserVo();
        BeanUtils.copyProperties(user, userVo);
        userVo.setPassword(null);
        return userVo;
    }

    /**
     * 生成 32 字节的安全随机数，并编码为 URL 安全的字符串。
     */
    private String createSignSecret() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * 使用用户 ID、过期时间和唯一编号生成 JWT。
     */
    private String createToken(SysUserEntity user) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("uid", user.getId());
        payload.put("expire_time", System.currentTimeMillis() + TOKEN_EXPIRE_MILLIS);
        payload.put("jti", IdUtil.simpleUUID());
        return JWTUtil.createToken(payload, JWT_SECRET.getBytes());
    }
}
