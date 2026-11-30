package com.lzh.models.order;

import com.alipay.api.AlipayClient;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.RedisUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 买家退款申请的身份、重复提交和金额边界回归测试。 */
class OrderPaymentServiceRefundTest {
    private JdbcTemplate jdbc;
    private OrderPaymentService service;

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcTemplate.class);
        service = new OrderPaymentService(jdbc, mock(AlipayClient.class), new AlipayProperties(),
                mock(PendingPaymentAuth.class), mock(RedisUtil.class));
    }

    @Test
    void studentCanApplyRefundForOwnPaidOrder() {
        mockStudentAndPayment("13800000000", "13800000000", new BigDecimal("100.00"), BigDecimal.ZERO);
        when(jdbc.queryForObject(contains("count(*) from order_refund"), eq(Long.class), eq("PAY-1"))).thenReturn(0L);
        when(jdbc.update(contains("insert into order_refund"), any(Object[].class))).thenReturn(1);

        String refundNo = service.applyStudentRefund(7L, request("PAY-1", "80.00"));

        assertNotNull(refundNo);
        verify(jdbc).update(contains("insert into order_refund"), any(Object[].class));
    }

    @Test
    void studentCannotApplyForAnotherBuyersOrder() {
        mockStudentAndPayment("13800000000", "13900000000", new BigDecimal("100.00"), BigDecimal.ZERO);

        assertThrows(BusinessException.class, () -> service.applyStudentRefund(7L, request("PAY-1", "50.00")));
        verify(jdbc, never()).update(contains("insert into order_refund"), any(Object[].class));
    }

    @Test
    void duplicatePendingApplicationIsRejected() {
        mockStudentAndPayment("13800000000", "13800000000", new BigDecimal("100.00"), BigDecimal.ZERO);
        when(jdbc.queryForObject(contains("count(*) from order_refund"), eq(Long.class), eq("PAY-1"))).thenReturn(1L);

        assertThrows(BusinessException.class, () -> service.applyStudentRefund(7L, request("PAY-1", "50.00")));
        verify(jdbc, never()).update(contains("insert into order_refund"), any(Object[].class));
    }

    @Test
    void amountCannotExceedRemainingRefundableAmount() {
        mockStudentAndPayment("13800000000", "13800000000", new BigDecimal("100.00"), new BigDecimal("60.00"));
        when(jdbc.queryForObject(contains("count(*) from order_refund"), eq(Long.class), eq("PAY-1"))).thenReturn(0L);

        assertThrows(BusinessException.class, () -> service.applyStudentRefund(7L, request("PAY-1", "50.00")));
        verify(jdbc, never()).update(contains("insert into order_refund"), any(Object[].class));
    }

    private void mockStudentAndPayment(String studentPhone, String paymentPhone, BigDecimal paid, BigDecimal refunded) {
        when(jdbc.queryForList(contains("from student where id"), eq(7L)))
                .thenReturn(List.of(new LinkedHashMap<>(Map.of("student_phone", studentPhone))));
        Map<String, Object> payment = new LinkedHashMap<>();
        payment.put("order_no", "PAY-1");
        payment.put("student_phone", paymentPhone);
        payment.put("status", "SUCCESS");
        payment.put("order_amount", paid);
        payment.put("refunded_amount", refunded);
        when(jdbc.queryForList(contains("from order_payment where order_no"), eq("PAY-1")))
                .thenReturn(List.of(payment));
    }

    private OrderModels.RefundCreateReq request(String paymentNo, String amount) {
        OrderModels.RefundCreateReq request = new OrderModels.RefundCreateReq();
        request.setPaymentOrderNo(paymentNo);
        request.setRefundAmount(new BigDecimal(amount));
        request.setReason("课程计划调整");
        return request;
    }
}