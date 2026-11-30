package com.lzh.models.order;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 支付宝异步通知公网入口；返回纯文本 success，不能套统一 JSON 响应。 */
@RestController
@RequestMapping("/alipay")
public class AlipayNotifyController {
    private final OrderPaymentService service;
    public AlipayNotifyController(OrderPaymentService service) { this.service = service; }

    @PostMapping(value = "/notify", produces = MediaType.TEXT_PLAIN_VALUE)
    public String notify(@RequestParam Map<String, String> parameters) {
        return service.handleNotify(parameters) ? "success" : "failure";
    }
}
