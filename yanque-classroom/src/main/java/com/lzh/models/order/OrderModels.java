package com.lzh.models.order;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 订单模块请求对象，响应使用与前端字段一致的只读 Map。 */
public final class OrderModels {
    private OrderModels() { }

    @Data
    public static class ProductSaveReq {
        @NotBlank(message = "课程内容不能为空") private String courseContent;
        @NotBlank(message = "上课方式不能为空") private String teachingMode;
        @NotNull @DecimalMin(value = "0.01", message = "价格必须大于0") private BigDecimal price;
    }

    @Data
    public static class PrepaySaveReq {
        @NotBlank(message = "学生姓名不能为空") private String studentName;
        @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确") private String studentPhone;
        @NotNull(message = "产品不能为空") private Long productId;
        @NotNull @DecimalMin("0.00") private BigDecimal discountAmount = BigDecimal.ZERO;
        private String orderStatus;
    }

    @Data
    public static class PaymentCreateReq {
        @NotBlank private String orderNo;
        @NotBlank private String prepayOrderNo;
        // 以下字段仅用于兼容既有前端，服务端始终从预支付订单重新读取可信数据。
        private String studentPhone;
        private String studentName;
        private String productId;
        private BigDecimal orderAmount;
    }

    @Data
    public static class RefundCreateReq {
        @NotBlank private String paymentOrderNo;
        @NotNull @DecimalMin(value = "0.01") private BigDecimal refundAmount;
        @NotBlank @Size(max = 200, message = "退款原因最多200字") private String reason;
    }

    /** 管理端驳回买家退款申请时填写的审核说明。 */
    @Data
    public static class RefundReviewReq {
        @NotBlank(message = "请填写驳回原因") @Size(max = 500, message = "驳回原因最多500字") private String reviewRemark;
    }

    @Data
    public static class CompleteProfileReq {
        @NotBlank private String orderNo;
        @NotBlank private String password;
        @NotBlank private String confirmPassword;
        @NotBlank private String education;
        @NotNull private Integer gradeYear;
        @NotBlank private String school;
        private String major;
    }
}
