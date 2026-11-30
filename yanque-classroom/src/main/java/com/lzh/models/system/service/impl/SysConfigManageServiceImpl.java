package com.lzh.models.system.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.config.SystemConfigService;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.system.mapper.SysConfigMapper;
import com.lzh.models.system.pojo.entity.SysConfigEntity;
import com.lzh.models.system.pojo.vo.reqvo.SysConfigCreateReq;
import com.lzh.models.system.pojo.vo.reqvo.SysConfigQueryReq;
import com.lzh.models.system.pojo.vo.reqvo.SysConfigUpdateReq;
import com.lzh.models.system.pojo.vo.resvo.SysConfigVo;
import com.lzh.models.system.service.SysConfigManageService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** 动态配置管理实现，负责唯一性、值格式校验和读取缓存失效。 */
@Service
public class SysConfigManageServiceImpl implements SysConfigManageService {

    private static final Set<String> BUILT_IN_KEYS = Set.of(
            "jwtSecret", "student.tag.options", "teaching.schedule.rule",
            "tos.upload.expire.seconds", "tos.preview.expire.seconds");

    private final SysConfigMapper mapper;
    private final SystemConfigService configService;
    private final ObjectMapper objectMapper;

    public SysConfigManageServiceImpl(SysConfigMapper mapper,
                                      SystemConfigService configService,
                                      ObjectMapper objectMapper) {
        this.mapper = mapper;
        this.configService = configService;
        this.objectMapper = objectMapper;
    }

    @Override
    public PageResult<SysConfigVo> query(SysConfigQueryReq query) {
        String keyword = StringUtils.hasText(query.getKeyword()) ? query.getKeyword().trim() : null;
        long total = mapper.count(keyword);
        List<SysConfigVo> list = total == 0 ? List.of() : mapper
                .selectPage(keyword, query.getOffset(), query.getPageSize())
                .stream().map(this::toVo).toList();
        return new PageResult<>(query.getPageNum(), query.getPageSize(), total, list);
    }

    @Override
    public SysConfigVo get(Long id) {
        return toVo(required(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SysConfigCreateReq req) {
        String key = req.getConfigKey().trim();
        String value = normalizeValue(req.getConfigValue());
        if (mapper.selectByKey(key) != null) throw invalid("配置Key已存在");
        validateValue(key, value);

        SysConfigEntity entity = new SysConfigEntity();
        entity.setConfigKey(key);
        entity.setConfigValue(value);
        try {
            if (mapper.insert(entity) != 1) throw invalid("新增动态配置失败");
        } catch (DuplicateKeyException exception) {
            throw invalid("配置Key已存在");
        }
        configService.invalidate(key);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, SysConfigUpdateReq req) {
        SysConfigEntity current = required(id);
        if (!req.hasAnyField()) throw invalid("至少传入一个需要修改的字段");

        String key = req.getConfigKey() == null ? current.getConfigKey() : req.getConfigKey().trim();
        String value = req.getConfigValue() == null ? current.getConfigValue() : normalizeValue(req.getConfigValue());
        if (!StringUtils.hasText(key)) throw invalid("配置Key不能为空");
        if (BUILT_IN_KEYS.contains(current.getConfigKey()) && !current.getConfigKey().equals(key)) {
            throw invalid("内置配置Key不能修改，只能调整配置值");
        }
        SysConfigEntity sameKey = mapper.selectByKey(key);
        if (sameKey != null && !id.equals(sameKey.getId())) throw invalid("配置Key已存在");
        validateValue(key, value);

        SysConfigEntity update = new SysConfigEntity();
        update.setId(id);
        if (req.getConfigKey() != null) update.setConfigKey(key);
        if (req.getConfigValue() != null) update.setConfigValue(value);
        try {
            if (mapper.updateById(update) != 1) throw invalid("修改动态配置失败");
        } catch (DuplicateKeyException exception) {
            throw invalid("配置Key已存在");
        }
        // Key 允许修改，因此旧 Key 和新 Key 的缓存都需要立即清理。
        configService.invalidate(current.getConfigKey());
        configService.invalidate(key);
    }

    @Override
    public void delete(Long id) {
        SysConfigEntity current = required(id);
        if (BUILT_IN_KEYS.contains(current.getConfigKey())) {
            throw invalid("内置配置被业务代码引用，不能删除");
        }
        if (mapper.deleteById(id) != 1) throw invalid("删除动态配置失败");
        configService.invalidate(current.getConfigKey());
    }

    /** 对已知业务配置执行更严格的范围校验，避免错误值影响上传和排课。 */
    private void validateValue(String key, String value) {
        if (!StringUtils.hasText(value)) throw invalid("配置值不能为空");
        if ("tos.upload.expire.seconds".equals(key) || "tos.preview.expire.seconds".equals(key)) {
            try {
                long seconds = Long.parseLong(value);
                if (seconds < 60 || seconds > 604800) throw invalid("TOS预签名有效期必须在60到604800秒之间");
            } catch (NumberFormatException exception) {
                throw invalid("TOS预签名有效期必须是整数秒数");
            }
        }
        if ("teaching.schedule.rule".equals(key)) {
            try {
                JsonNode root = objectMapper.readTree(value);
                if (!root.isObject()) throw invalid("排课规则必须是JSON对象");
                if (!root.path("classDays").isArray() || !root.path("selfStudyDays").isArray()
                        || !root.path("restDays").isArray()) {
                    throw invalid("排课规则必须包含classDays、selfStudyDays和restDays数组");
                }
            } catch (BusinessException exception) {
                throw exception;
            } catch (Exception exception) {
                throw invalid("排课规则不是合法JSON");
            }
        }
        // 对自定义 JSON 值做基础语法校验，普通文本不受影响。
        if ((value.startsWith("{") || value.startsWith("[")) && !"teaching.schedule.rule".equals(key)) {
            try {
                objectMapper.readTree(value);
            } catch (Exception exception) {
                throw invalid("配置值看起来是JSON，但格式不合法");
            }
        }
    }

    private SysConfigEntity required(Long id) {
        SysConfigEntity entity = mapper.selectById(id);
        if (entity == null) throw invalid("动态配置不存在");
        return entity;
    }

    private SysConfigVo toVo(SysConfigEntity entity) {
        SysConfigVo vo = new SysConfigVo();
        vo.setId(entity.getId());
        vo.setConfigKey(entity.getConfigKey());
        vo.setConfigValue(entity.getConfigValue());
        vo.setValueType(inferType(entity.getConfigValue()));
        vo.setBuiltIn(BUILT_IN_KEYS.contains(entity.getConfigKey()));
        return vo;
    }

    /** 类型仅用于页面呈现，不写入数据库。 */
    private String inferType(String value) {
        String text = value == null ? "" : value.trim();
        if (text.startsWith("{") || text.startsWith("[")) return "JSON";
        if ("true".equalsIgnoreCase(text) || "false".equalsIgnoreCase(text)) return "BOOLEAN";
        try {
            new BigDecimal(text);
            return "NUMBER";
        } catch (NumberFormatException ignored) {
            return "TEXT";
        }
    }

    private String normalizeValue(String value) {
        return value == null ? "" : value.trim();
    }

    private BusinessException invalid(String message) {
        return BusinessException.of(CommonCode.PARAM_ERROR, message);
    }
}
