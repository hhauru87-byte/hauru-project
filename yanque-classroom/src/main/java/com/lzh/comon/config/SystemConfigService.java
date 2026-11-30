package com.lzh.comon.config;

import com.lzh.models.system.mapper.SystemConfigValueMapper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 动态配置读取服务。
 *
 * <p>使用 10 秒本地缓存降低预签名高峰期对 MySQL 的访问压力；缓存很短，后台修改
 * 配置后即使未主动失效，也会很快读取到新值。</p>
 */
@Component
public class SystemConfigService {

    private static final long CACHE_MILLIS = Duration.ofSeconds(10).toMillis();

    private final SystemConfigValueMapper mapper;
    private final Map<String, CachedValue> cache = new ConcurrentHashMap<>();

    public SystemConfigService(SystemConfigValueMapper mapper) {
        this.mapper = mapper;
    }

    /** 优先读取本地缓存，未命中时查询数据库并转换为声明的目标类型。 */
    public <T> T get(SystemConfigItem<T> item) {
        long now = System.currentTimeMillis();
        CachedValue cached = cache.get(item.key());
        if (cached != null && cached.expiresAt() > now) {
            return convert(cached.value(), item);
        }

        String databaseValue = mapper.selectValue(item.key());
        Object value = StringUtils.hasText(databaseValue) ? databaseValue.trim() : item.defaultValue();
        cache.put(item.key(), new CachedValue(value, now + CACHE_MILLIS));
        return convert(value, item);
    }

    /** 配置管理接口修改指定 Key 时可调用此方法立即清除缓存。 */
    public void invalidate(String key) {
        cache.remove(key);
    }

    /** 当前作业上传只使用 String、Integer、Long 和 Boolean，显式转换便于发现脏配置。 */
    @SuppressWarnings("unchecked")
    private <T> T convert(Object value, SystemConfigItem<T> item) {
        try {
            if (item.type().isInstance(value)) {
                return (T) value;
            }
            String text = String.valueOf(value).trim();
            if (item.type() == Long.class) return (T) Long.valueOf(text);
            if (item.type() == Integer.class) return (T) Integer.valueOf(text);
            if (item.type() == Boolean.class) return (T) Boolean.valueOf(text);
            return (T) text;
        } catch (RuntimeException ignored) {
            // 数据库配置被误填时使用代码默认值，避免上传服务整体不可用。
            return item.defaultValue();
        }
    }

    /** 缓存值及其绝对过期时间。 */
    private record CachedValue(Object value, long expiresAt) {
    }
}
