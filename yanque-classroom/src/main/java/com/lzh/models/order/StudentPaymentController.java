package com.lzh.models.order;

import com.lzh.comon.apires.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 学生缴费阶段接口；手机号只取自已校验的短期 Token。 */
@RestController
@RequestMapping("/student/pending")
public class StudentPaymentController {
    private final OrderPaymentService service;
    public StudentPaymentController(OrderPaymentService service) { this.service = service; }

    @PostMapping("/order/createOrderNo")
    public ApiResponse<Map<String, Object>> createOrderNo(HttpServletRequest request) { return ApiResponse.success(service.createOrderNo(phone(request))); }
    @PostMapping("/order/createPaymentOrder")
    public ApiResponse<Map<String, Object>> createPayment(HttpServletRequest request, @Valid @RequestBody OrderModels.PaymentCreateReq req) {
        return ApiResponse.success(service.createPayment(phone(request), req));
    }
    @GetMapping("/order/paymentReturnInfo")
    public ApiResponse<Map<String, Object>> paymentInfo(HttpServletRequest request, @RequestParam String orderNo) {
        return ApiResponse.success(service.paymentInfo(phone(request), orderNo));
    }
    @PostMapping("/profile/completeProfile")
    public ApiResponse<Map<String, Object>> completeProfile(HttpServletRequest request, @Valid @RequestBody OrderModels.CompleteProfileReq req) {
        return ApiResponse.success(service.completeProfile(phone(request), req));
    }
    private String phone(HttpServletRequest request) { return String.valueOf(request.getAttribute(PendingPaymentAuth.PHONE_ATTRIBUTE)); }
}
