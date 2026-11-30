package com.lzh.models.order;

import com.lzh.comon.apires.ApiResponse;
import com.lzh.models.student.StudentContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 学生端订单与退款申请接口。
 *
 * <p>学生身份只从已校验的学生 Token 获取，不能通过请求参数冒充其他买家。</p>
 */
@RestController
@RequestMapping("/student")
public class StudentOrderController {
    private final OrderPaymentService service;

    public StudentOrderController(OrderPaymentService service) {
        this.service = service;
    }

    /** 查询当前学生已经支付成功的购买订单。 */
    @GetMapping("/orders")
    public ApiResponse<List<Map<String, Object>>> orders() {
        return ApiResponse.success(service.studentOrders(StudentContext.requireStudentId()));
    }

    /** 查询当前学生提交过的全部退款申请。 */
    @GetMapping("/refund-applications")
    public ApiResponse<List<Map<String, Object>>> refundApplications() {
        return ApiResponse.success(service.studentRefunds(StudentContext.requireStudentId()));
    }

    /** 提交买家退款申请；这里只进入待审核状态，不直接调用支付宝。 */
    @PostMapping("/refund-applications")
    public ApiResponse<String> applyRefund(@Valid @RequestBody OrderModels.RefundCreateReq req) {
        return ApiResponse.success(service.applyStudentRefund(StudentContext.requireStudentId(), req));
    }
}