package com.lzh.models.order;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 管理端产品、预支付单、支付流水和退款 REST 接口。 */
@RestController
@RequestMapping("/api")
public class OrderAdminController {
    private final OrderPaymentService service;
    public OrderAdminController(OrderPaymentService service) { this.service = service; }

    @GetMapping("/products") @RequirePermission(PermissionCodes.ORDER_READ)
    public ApiResponse<List<Map<String, Object>>> products() { return ApiResponse.success(service.products()); }
    @PostMapping("/products") @RequirePermission(PermissionCodes.ORDER_WRITE)
    public ApiResponse<Long> createProduct(@Valid @RequestBody OrderModels.ProductSaveReq req) { return ApiResponse.success(service.createProduct(req)); }
    @PutMapping("/products/{id}") @RequirePermission(PermissionCodes.ORDER_WRITE)
    public ApiResponse<Void> updateProduct(@PathVariable Long id, @Valid @RequestBody OrderModels.ProductSaveReq req) { service.updateProduct(id, req); return ApiResponse.success(); }
    @DeleteMapping("/products/{id}") @RequirePermission(PermissionCodes.ORDER_DELETE)
    public ApiResponse<Void> deleteProduct(@PathVariable Long id) { service.deleteProduct(id); return ApiResponse.success(); }

    @GetMapping("/prepayOrders") @RequirePermission(PermissionCodes.ORDER_READ)
    public ApiResponse<PageResult<Map<String, Object>>> prepayOrders(@RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize, @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResponse.success(service.prepayOrders(pageNum, pageSize, keyword, status));
    }
    @PostMapping("/prepayOrders") @RequirePermission(PermissionCodes.ORDER_WRITE)
    public ApiResponse<Long> createPrepay(@Valid @RequestBody OrderModels.PrepaySaveReq req) { return ApiResponse.success(service.createPrepay(req)); }
    @PutMapping("/prepayOrders/{id}") @RequirePermission(PermissionCodes.ORDER_WRITE)
    public ApiResponse<Void> updatePrepay(@PathVariable Long id, @Valid @RequestBody OrderModels.PrepaySaveReq req) { service.updatePrepay(id, req); return ApiResponse.success(); }
    @DeleteMapping("/prepayOrders/{id}") @RequirePermission(PermissionCodes.ORDER_DELETE)
    public ApiResponse<Void> deletePrepay(@PathVariable Long id) { service.deletePrepay(id); return ApiResponse.success(); }

    @GetMapping("/orders") @RequirePermission(PermissionCodes.ORDER_READ)
    public ApiResponse<PageResult<Map<String, Object>>> payments(@RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize, @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResponse.success(service.payments(pageNum, pageSize, keyword, status));
    }
    @GetMapping("/refundOrders") @RequirePermission(PermissionCodes.ORDER_READ)
    public ApiResponse<PageResult<Map<String, Object>>> refunds(@RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize, @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return ApiResponse.success(service.refunds(pageNum, pageSize, keyword, status));
    }
    @PostMapping("/refundOrders/create") @RequirePermission(PermissionCodes.ORDER_REFUND)
    public ApiResponse<String> refund(@Valid @RequestBody OrderModels.RefundCreateReq req) { return ApiResponse.success(service.createRefund(req)); }

    /** 审核通过买家申请后才真正调用支付宝退款。 */
    @PostMapping("/refundOrders/{refundOrderNo}/approve") @RequirePermission(PermissionCodes.ORDER_REFUND)
    public ApiResponse<String> approveRefund(@PathVariable String refundOrderNo) {
        return ApiResponse.success(service.approveRefund(refundOrderNo));
    }

    /** 驳回买家申请仅更新本地审核状态，不占用支付单可退金额。 */
    @PostMapping("/refundOrders/{refundOrderNo}/reject") @RequirePermission(PermissionCodes.ORDER_REFUND)
    public ApiResponse<Void> rejectRefund(@PathVariable String refundOrderNo,
                                          @Valid @RequestBody OrderModels.RefundReviewReq req) {
        service.rejectRefund(refundOrderNo, req);
        return ApiResponse.success();
    }
}
