package com.lzh.models.prompt;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDateTime;

/** 提示词模板管理请求与响应模型。 */
public final class PromptModels {
    private PromptModels() {}

    @Data public static class QueryReq {
        private String keyword; private String agentCode; private String status;
        private Integer pageNum = 1; private Integer pageSize = 10;
        public int page() { return pageNum == null ? 1 : Math.max(1, pageNum); }
        public int size() { return pageSize == null ? 10 : Math.max(1, Math.min(100, pageSize)); }
        public int offset() { return (page() - 1) * size(); }
    }

    @Data public static class CreateReq {
        @NotBlank(message = "提示词编码不能为空")
        @Pattern(regexp = "[a-z][a-z0-9_]{1,99}", message = "编码只能使用小写字母、数字和下划线，并以字母开头")
        private String code;
        @NotBlank(message = "提示词名称不能为空") @Size(max = 100, message = "名称不能超过100个字符") private String name;
        @NotBlank(message = "Agent编码不能为空")
        @Pattern(regexp = "[a-z][a-z0-9_]{1,99}", message = "Agent编码只能使用小写字母、数字和下划线，并以字母开头")
        private String agentCode;
        @Size(max = 500, message = "使用场景不能超过500个字符") private String description;
        @Pattern(regexp = "ENABLED|DISABLED", message = "状态只能是ENABLED或DISABLED") private String status = "ENABLED";
        @NotBlank(message = "初始提示词正文不能为空") @Size(max = 50000, message = "提示词正文不能超过50000个字符") private String content;
        /** JSON对象或字符串数组；为空时根据正文占位符自动生成。 */
        private String variables;
        @Size(max = 500, message = "版本说明不能超过500个字符") private String changeNote;
        private Boolean publishNow = false;
    }

    @Data public static class UpdateReq {
        @NotBlank(message = "提示词名称不能为空") @Size(max = 100, message = "名称不能超过100个字符") private String name;
        @NotBlank(message = "Agent编码不能为空")
        @Pattern(regexp = "[a-z][a-z0-9_]{1,99}", message = "Agent编码只能使用小写字母、数字和下划线，并以字母开头")
        private String agentCode;
        @Size(max = 500, message = "使用场景不能超过500个字符") private String description;
        @Pattern(regexp = "ENABLED|DISABLED", message = "状态只能是ENABLED或DISABLED") private String status;
    }

    @Data public static class VersionCreateReq {
        @NotBlank(message = "提示词正文不能为空") @Size(max = 50000, message = "提示词正文不能超过50000个字符") private String content;
        private String variables;
        @Size(max = 500, message = "版本说明不能超过500个字符") private String changeNote;
    }

    @Data public static class PublishReq {
        @NotNull(message = "版本ID不能为空") @Positive(message = "版本ID不合法") private Long versionId;
    }

    @Data public static class TemplateVo {
        private Long id; private String code; private String name; private String agentCode;
        private String description; private String status; private Long activeVersionId;
        private Integer activeVersionNo; private Integer versionCount; private Long createBy;
        private LocalDateTime createTime; private Long updateBy; private LocalDateTime updateTime;
    }

    @Data public static class VersionVo {
        private Long id; private Long templateId; private Integer versionNo; private String content;
        private String variables; private String changeNote; private Boolean active; private Long createBy;
        private LocalDateTime createTime; private LocalDateTime updateTime;
    }

    @Data public static class ActivePromptVo {
        private Long templateId; private String code; private String name; private String agentCode;
        private Long versionId; private Integer versionNo; private String content; private String variables;
        private LocalDateTime publishedAt;
    }
}
