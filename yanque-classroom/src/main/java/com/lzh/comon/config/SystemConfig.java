package com.lzh.comon.config;

/** 集中声明业务代码使用的动态配置 Key，避免散落魔法字符串。 */
public final class SystemConfig {
    /** TOS 上传预签名有效期，单位秒。 */
    public static final SystemConfigItem<Long> TOS_UPLOAD_EXPIRE_SECONDS =
            new SystemConfigItem<>("tos.upload.expire.seconds", 600L, Long.class);
    /** TOS 下载/预览预签名有效期，单位秒。 */
    public static final SystemConfigItem<Long> TOS_PREVIEW_EXPIRE_SECONDS =
            new SystemConfigItem<>("tos.preview.expire.seconds", 300L, Long.class);

    private SystemConfig() {
    }
}
