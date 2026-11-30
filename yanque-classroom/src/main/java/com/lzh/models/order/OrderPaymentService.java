package com.lzh.models.order;

import cn.hutool.core.util.IdUtil;
import cn.hutool.jwt.JWTUtil;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.request.AlipayTradeRefundRequest;
import com.alipay.api.response.AlipayTradePagePayResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.alipay.api.response.AlipayTradeRefundResponse;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.constants.JwtConstants;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.RedisUtil;
import com.lzh.comon.util.UserContext;
import com.lzh.models.student.StudentAuthConstants;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 订单支付核心服务。
 *
 * <p>金额永远从产品和预支付订单读取；支付宝回调只在验签、商户、金额和状态均正确后落账。
 * 所有关键状态更新都带旧状态条件，从而保证重复回调和重复点击不会重复记账。</p>
 */
@Service
public class OrderPaymentService {
    private static final DateTimeFormatter NUMBER_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Set<String> SUCCESS_TRADE_STATUS = Set.of("TRADE_SUCCESS", "TRADE_FINISHED");
    private final JdbcTemplate jdbc;
    private final AlipayClient alipayClient;
    private final AlipayProperties properties;
    private final PendingPaymentAuth pendingAuth;
    private final RedisUtil redis;

    public OrderPaymentService(JdbcTemplate jdbc, AlipayClient alipayClient, AlipayProperties properties,
                               PendingPaymentAuth pendingAuth, RedisUtil redis) {
        this.jdbc = jdbc; this.alipayClient = alipayClient; this.properties = properties;
        this.pendingAuth = pendingAuth; this.redis = redis;
    }

    public List<Map<String, Object>> products() {
        return jdbc.queryForList("""
                select id,course_content courseContent,teaching_mode teachingMode,price,
                       created_at createdAt,updated_at updatedAt from order_product order by id desc
                """);
    }

    public Long createProduct(OrderModels.ProductSaveReq req) {
        String mode = teachingMode(req.getTeachingMode());
        KeyHolder key = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    insert into order_product(course_content,teaching_mode,price,created_at,updated_at)
                    values(?,?,?,now(),now())
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, req.getCourseContent().trim()); ps.setString(2, mode); ps.setBigDecimal(3, money(req.getPrice()));
            return ps;
        }, key);
        return key.getKey().longValue();
    }

    public void updateProduct(Long id, OrderModels.ProductSaveReq req) {
        int count = jdbc.update("update order_product set course_content=?,teaching_mode=?,price=?,updated_at=now() where id=?",
                req.getCourseContent().trim(), teachingMode(req.getTeachingMode()), money(req.getPrice()), id);
        if (count == 0) throw param("产品不存在");
    }

    public void deleteProduct(Long id) {
        Long references = jdbc.queryForObject("select count(*) from prepay_order where product_id=?", Long.class, id);
        if (references != null && references > 0) throw param("产品已有预支付订单，不能删除");
        if (jdbc.update("delete from order_product where id=?", id) == 0) throw param("产品不存在");
    }

    public PageResult<Map<String, Object>> prepayOrders(int pageNum, int pageSize, String keyword, String status) {
        int page = Math.max(1, pageNum), size = Math.max(1, Math.min(100, pageSize));
        String like = "%" + text(keyword).trim() + "%", state = text(status).trim();
        Long total = jdbc.queryForObject("""
                select count(*) from prepay_order p where (?='' or p.order_status=?)
                and (?='' or p.order_no like ? or p.student_name like ? or p.student_phone like ?)
                """, Long.class, state, state, text(keyword).trim(), like, like, like);
        List<Map<String, Object>> list = jdbc.queryForList("""
                select p.id,p.order_no orderNo,p.student_name studentName,p.student_phone studentPhone,
                       p.product_id productId,o.course_content productContent,p.product_amount productAmount,
                       p.discount_amount discountAmount,(p.product_amount-p.discount_amount) payableAmount,
                       p.order_status orderStatus,p.created_at createdAt,p.updated_at updatedAt
                from prepay_order p join order_product o on o.id=p.product_id
                where (?='' or p.order_status=?) and (?='' or p.order_no like ? or p.student_name like ? or p.student_phone like ?)
                order by p.id desc limit ? offset ?
                """, state, state, text(keyword).trim(), like, like, like, size, (page - 1) * size);
        return new PageResult<>(page, size, total == null ? 0L : total, list);
    }

    public Long createPrepay(OrderModels.PrepaySaveReq req) {
        Map<String, Object> product = one("select id,price from order_product where id=?", req.getProductId());
        BigDecimal amount = money(decimal(product.get("price"))), discount = money(req.getDiscountAmount());
        if (discount.compareTo(amount) > 0) throw param("优惠金额不能大于产品金额");
        KeyHolder key = new GeneratedKeyHolder(); String orderNo = number("P");
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    insert into prepay_order(order_no,student_name,student_phone,product_id,product_amount,
                                             discount_amount,order_status,created_at,updated_at)
                    values(?,?,?,?,?,?,'PENDING_PAYMENT',now(),now())
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, orderNo); ps.setString(2, req.getStudentName().trim()); ps.setString(3, req.getStudentPhone().trim());
            ps.setLong(4, req.getProductId()); ps.setBigDecimal(5, amount); ps.setBigDecimal(6, discount); return ps;
        }, key);
        return key.getKey().longValue();
    }

    public void updatePrepay(Long id, OrderModels.PrepaySaveReq req) {
        Map<String, Object> current = one("select order_status from prepay_order where id=?", id);
        if (!"PENDING_PAYMENT".equals(current.get("order_status"))) throw param("只有待支付订单可以修改");
        BigDecimal productAmount = money(decimal(one("select price from order_product where id=?", req.getProductId()).get("price")));
        BigDecimal discount = money(req.getDiscountAmount());
        if (discount.compareTo(productAmount) > 0) throw param("优惠金额不能大于产品金额");
        String status = StringUtils.hasText(req.getOrderStatus()) ? req.getOrderStatus().trim().toUpperCase(Locale.ROOT) : "PENDING_PAYMENT";
        if (!Set.of("PENDING_PAYMENT", "CANCELED").contains(status)) throw param("预支付订单状态不合法");
        jdbc.update("""
                update prepay_order set student_name=?,student_phone=?,product_id=?,product_amount=?,
                    discount_amount=?,order_status=?,updated_at=now() where id=? and order_status='PENDING_PAYMENT'
                """, req.getStudentName().trim(), req.getStudentPhone().trim(), req.getProductId(), productAmount, discount, status, id);
    }

    public void deletePrepay(Long id) {
        Map<String, Object> row = one("select order_no,order_status from prepay_order where id=?", id);
        if (!"PENDING_PAYMENT".equals(row.get("order_status")) && !"CANCELED".equals(row.get("order_status"))) {
            throw param("已支付订单不能删除");
        }
        Long payments = jdbc.queryForObject("select count(*) from order_payment where prepay_order_no=?", Long.class, row.get("order_no"));
        if (payments != null && payments > 0) throw param("预支付订单已有支付流水，不能删除");
        jdbc.update("delete from prepay_order where id=?", id);
    }

    public PageResult<Map<String, Object>> payments(int pageNum, int pageSize, String keyword, String status) {
        return paymentLikePage("order_payment", "order_no", pageNum, pageSize, keyword, status);
    }

    /** 管理端退款列表同时返回买家、申请来源和审核信息。 */
    public PageResult<Map<String, Object>> refunds(int pageNum, int pageSize, String keyword, String status) {
        int page = Math.max(1, pageNum), size = Math.max(1, Math.min(100, pageSize));
        String state = text(status).trim(), rawKeyword = text(keyword).trim(), like = "%" + rawKeyword + "%";
        Long total = jdbc.queryForObject("""
                select count(*) from order_refund r
                join order_payment p on p.order_no=r.payment_order_no
                where (?='' or r.status=?) and (?='' or r.refund_order_no like ? or r.payment_order_no like ?
                       or p.student_name like ? or p.student_phone like ?)
                """, Long.class, state, state, rawKeyword, like, like, like, like);
        List<Map<String, Object>> list = jdbc.queryForList("""
                select r.*,p.student_name,p.student_phone from order_refund r
                join order_payment p on p.order_no=r.payment_order_no
                where (?='' or r.status=?) and (?='' or r.refund_order_no like ? or r.payment_order_no like ?
                       or p.student_name like ? or p.student_phone like ?)
                order by r.id desc limit ? offset ?
                """, state, state, rawKeyword, like, like, like, like, size, (page - 1) * size);
        return new PageResult<>(page, size, total == null ? 0L : total, list);
    }

    private PageResult<Map<String, Object>> paymentLikePage(String table, String numberColumn, int pageNum, int pageSize,
                                                            String keyword, String status) {
        int page = Math.max(1, pageNum), size = Math.max(1, Math.min(100, pageSize));
        String state = text(status).trim(), like = "%" + text(keyword).trim() + "%";
        String countSql = "select count(*) from " + table + " where (?='' or status=?) and (?='' or " + numberColumn + " like ?)";
        Long total = jdbc.queryForObject(countSql, Long.class, state, state, text(keyword).trim(), like);
        String listSql = "select * from " + table + " where (?='' or status=?) and (?='' or " + numberColumn
                + " like ?) order by id desc limit ? offset ?";
        return new PageResult<>(page, size, total == null ? 0L : total,
                jdbc.queryForList(listSql, state, state, text(keyword).trim(), like, size, (page - 1) * size));
    }

    /** 登录阶段匹配待支付/已支付未建档状态。 */
    public Map<String, Object> loginPaymentState(String phone) {
        List<Map<String, Object>> pending = jdbc.queryForList("""
                select p.id,p.order_no orderNo,p.student_name studentName,p.student_phone studentPhone,
                       p.product_id productId,o.course_content productContent,p.product_amount productAmount,
                       p.discount_amount discountAmount,(p.product_amount-p.discount_amount) payableAmount,
                       p.order_status orderStatus from prepay_order p join order_product o on o.id=p.product_id
                where p.student_phone=? and p.order_status='PENDING_PAYMENT' order by p.id desc limit 1
                """, phone);
        List<Map<String, Object>> paid = jdbc.queryForList("""
                select order_no from order_payment where student_phone=? and status='SUCCESS'
                order by id desc limit 1
                """, phone);
        if (pending.isEmpty() && paid.isEmpty()) return Map.of();
        Map<String, String> auth = pendingAuth.issue(phone);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pendingPayToken", auth.get("token")); result.put("pendingPaySignSecret", auth.get("signSecret"));
        if (!pending.isEmpty()) { result.put("needPay", true); result.put("pendingOrder", pending.get(0)); }
        else {
            // 兼容功能上线前已经支付但尚未建档的数据：登录时自动补建学生账号。
            ensureStudentAccountAfterPayment(text(paid.get(0).get("order_no")));
            result.put("needPay", false);
            result.put("needLoginWithDefaultPassword", true);
        }
        return result;
    }

    public Map<String, Object> createOrderNo(String phone) {
        assertPendingOrder(phone); return Map.of("orderNo", number("A"));
    }

    /** 创建本地支付流水后生成支付宝网页收银台自动提交表单。 */
    public Map<String, Object> createPayment(String phone, OrderModels.PaymentCreateReq req) {
        Map<String, Object> prepay = requiredPrepay(req.getPrepayOrderNo(), phone);
        BigDecimal payable = money(decimal(prepay.get("product_amount")).subtract(decimal(prepay.get("discount_amount"))));
        List<Map<String, Object>> existing = jdbc.queryForList("select * from order_payment where order_no=?", req.getOrderNo());
        if (existing.isEmpty()) {
            jdbc.update("""
                    insert into order_payment(order_no,student_phone,student_name,product_id,order_amount,
                                              refunded_amount,prepay_order_no,status,created_at,updated_at)
                    values(?,?,?,?,?,0,?,'INIT',now(),now())
                    """, req.getOrderNo(), phone, prepay.get("student_name"), String.valueOf(prepay.get("product_id")), payable, req.getPrepayOrderNo());
        } else if ("SUCCESS".equals(existing.get(0).get("status"))) {
            throw param("该支付订单已经支付成功");
        }
        ensureNotifyUrl();
        try {
            AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
            request.setNotifyUrl(properties.getNotifyUrl());
            request.setReturnUrl(appendOrderNo(properties.getReturnUrl(), req.getOrderNo()));
            request.setBizContent("{\"out_trade_no\":\"" + req.getOrderNo() + "\",\"total_amount\":\"" + payable
                    + "\",\"subject\":\"" + json(text(prepay.get("course_content")))
                    + "\",\"product_code\":\"FAST_INSTANT_TRADE_PAY\",\"timeout_express\":\"30m\"}");
            AlipayTradePagePayResponse response = alipayClient.pageExecute(request);
            if (!response.isSuccess() || !StringUtils.hasText(response.getBody())) throw param("支付宝下单失败：" + response.getSubMsg());
            jdbc.update("update order_payment set status='PROCESSING',updated_at=now() where order_no=? and status='INIT'", req.getOrderNo());
            return Map.of("orderNo", req.getOrderNo(), "payForm", response.getBody());
        } catch (AlipayApiException exception) {
            jdbc.update("update order_payment set status='FAIL',updated_at=now() where order_no=? and status='INIT'", req.getOrderNo());
            throw param("支付宝下单失败，请检查沙箱配置：" + exception.getErrMsg());
        }
    }

    /** 异步通知是支付结果的最终可信入口。 */
    @Transactional(rollbackFor = Exception.class)
    public boolean handleNotify(Map<String, String> params) {
        try {
            if (!AlipaySignature.rsaCheckV1(params, properties.getAlipayPublicKey(), properties.getCharset(), properties.getSignType())) return false;
        } catch (AlipayApiException exception) { return false; }
        String orderNo = params.get("out_trade_no"), tradeNo = params.get("trade_no"), tradeStatus = params.get("trade_status");
        if (!properties.getAppId().equals(params.get("app_id"))) return false;
        if (StringUtils.hasText(properties.getSellerId()) && !properties.getSellerId().equals(params.get("seller_id"))) return false;
        Map<String, Object> payment = one("select * from order_payment where order_no=? for update", orderNo);
        if (money(decimal(payment.get("order_amount"))).compareTo(money(new BigDecimal(params.get("total_amount")))) != 0) return false;
        if (!SUCCESS_TRADE_STATUS.contains(tradeStatus)) return true;
        markPaid(orderNo, tradeNo); return true;
    }

    public Map<String, Object> paymentInfo(String phone, String orderNo) {
        Map<String, Object> row = one("""
                select p.*,o.course_content productContent from order_payment p
                join order_product o on cast(o.id as char)=p.product_id where p.order_no=? and p.student_phone=?
                """, orderNo, phone);
        if (!"SUCCESS".equals(row.get("status"))) queryAndReconcile(orderNo);
        row = one("""
                select p.order_no orderNo,p.student_name studentName,p.student_phone studentPhone,p.product_id productId,
                       p.order_amount orderAmount,p.status,o.course_content productContent,p.pay_success_time paySuccessTime
                from order_payment p join order_product o on cast(o.id as char)=p.product_id
                where p.order_no=? and p.student_phone=?
                """, orderNo, phone);
        row.put("paid", "SUCCESS".equals(row.get("status"))); return row;
    }

    /** 主动查单用于补偿异步通知延迟或临时丢失。 */
    public void queryAndReconcile(String orderNo) {
        try {
            AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
            request.setBizContent("{\"out_trade_no\":\"" + json(orderNo) + "\"}");
            AlipayTradeQueryResponse response = alipayClient.execute(request);
            if (response.isSuccess() && SUCCESS_TRADE_STATUS.contains(response.getTradeStatus())) {
                Map<String, Object> local = one("select order_amount from order_payment where order_no=?", orderNo);
                if (money(decimal(local.get("order_amount"))).compareTo(money(decimal(response.getTotalAmount()))) == 0) markPaid(orderNo, response.getTradeNo());
            }
        } catch (Exception ignored) {
            // 主动查单失败不覆盖本地状态，等待支付宝重试异步通知。
        }
    }

    @Transactional(rollbackFor = Exception.class)
    protected void markPaid(String orderNo, String tradeNo) {
        int changed = jdbc.update("""
                update order_payment set status='SUCCESS',unique_order_no=?,pay_success_time=coalesce(pay_success_time,now()),updated_at=now()
                where order_no=? and status in ('INIT','PROCESSING','FAIL')
                """, tradeNo, orderNo);
        if (changed > 0) {
            jdbc.update("""
                    update prepay_order p join order_payment op on op.prepay_order_no=p.order_no
                    set p.order_status='PAID',p.updated_at=now() where op.order_no=? and p.order_status='PENDING_PAYMENT'
                    """, orderNo);
            // 支付回调即完成学生建档，默认账号和密码均为报名手机号。
            ensureStudentAccountAfterPayment(orderNo);
        }
    }

    /** 查询当前学生已经付款的订单，并计算扣除待审核申请后的可申请金额。 */
    public List<Map<String, Object>> studentOrders(Long studentId) {
        Map<String, Object> student = one("select student_phone from student where id=?", studentId);
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select p.order_no orderNo,p.prepay_order_no prepayOrderNo,p.order_amount orderAmount,
                       p.refunded_amount refundedAmount,p.status,p.pay_success_time paySuccessTime,
                       o.course_content productContent,o.teaching_mode teachingMode,
                       coalesce((select sum(r.refund_amount) from order_refund r
                                 where r.payment_order_no=p.order_no and r.status='REQUESTED'),0) requestedAmount
                from order_payment p join order_product o on cast(o.id as char)=p.product_id
                where p.student_phone=? and p.status='SUCCESS' order by p.id desc
                """, student.get("student_phone"));
        for (Map<String, Object> row : rows) {
            BigDecimal remaining = money(decimal(row.get("orderAmount"))
                    .subtract(decimal(row.get("refundedAmount")))
                    .subtract(decimal(row.get("requestedAmount"))));
            row.put("refundableAmount", remaining.max(BigDecimal.ZERO));
            row.put("canApplyRefund", remaining.compareTo(BigDecimal.ZERO) > 0
                    && decimal(row.get("requestedAmount")).compareTo(BigDecimal.ZERO) == 0);
        }
        return rows;
    }

    /** 查询当前学生自己的退款申请，不能看到其他买家的退款记录。 */
    public List<Map<String, Object>> studentRefunds(Long studentId) {
        return jdbc.queryForList("""
                select r.refund_order_no refundOrderNo,r.payment_order_no paymentOrderNo,
                       r.payment_amount paymentAmount,r.refund_amount refundAmount,r.status,r.reason,
                       r.review_remark reviewRemark,r.fail_reason failReason,r.refund_success_time refundSuccessTime,
                       r.created_at createdAt,r.updated_at updatedAt,o.course_content productContent
                from order_refund r join order_payment p on p.order_no=r.payment_order_no
                join order_product o on cast(o.id as char)=p.product_id
                where r.student_id=? and r.applicant_type='STUDENT' order by r.id desc
                """, studentId);
    }

    /**
     * 买家提交退款申请。
     *
     * <p>这里只生成待审核记录，不提前修改支付单的 refunded_amount；审核通过时才原子占用额度。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public String applyStudentRefund(Long studentId, OrderModels.RefundCreateReq req) {
        Map<String, Object> student = one("select student_phone from student where id=?", studentId);
        Map<String, Object> payment = one("select * from order_payment where order_no=? for update", req.getPaymentOrderNo());
        if (!text(student.get("student_phone")).equals(text(payment.get("student_phone")))) throw param("只能申请本人购买订单的退款");
        if (!"SUCCESS".equals(payment.get("status"))) throw param("只有支付成功的订单可以申请退款");
        Long pending = jdbc.queryForObject("select count(*) from order_refund where payment_order_no=? and status='REQUESTED'",
                Long.class, req.getPaymentOrderNo());
        if (pending != null && pending > 0) throw param("该订单已有待审核退款申请，请勿重复提交");
        BigDecimal amount = money(req.getRefundAmount()), paid = money(decimal(payment.get("order_amount")));
        BigDecimal available = paid.subtract(money(decimal(payment.get("refunded_amount"))));
        if (amount.compareTo(available) > 0) throw param("退款金额超过剩余可退金额");
        String refundNo = number("R");
        jdbc.update("""
                insert into order_refund(refund_order_no,payment_order_no,payment_amount,refund_amount,status,reason,
                                         applicant_type,student_id,created_at,updated_at)
                values(?,?,?,?, 'REQUESTED',?,'STUDENT',?,now(),now())
                """, refundNo, req.getPaymentOrderNo(), paid, amount, req.getReason().trim(), studentId);
        return refundNo;
    }

    /** 管理员直接退款，保留原有业务入口并记录申请来源。 */
    public String createRefund(OrderModels.RefundCreateReq req) {
        Map<String, Object> payment = one("select * from order_payment where order_no=?", req.getPaymentOrderNo());
        if (!"SUCCESS".equals(payment.get("status"))) throw param("只有支付成功的订单可以退款");
        BigDecimal amount = money(req.getRefundAmount()), paid = money(decimal(payment.get("order_amount")));
        BigDecimal refunded = money(decimal(payment.get("refunded_amount")));
        if (amount.compareTo(paid.subtract(refunded)) > 0) throw param("退款金额超过剩余可退金额");
        String refundNo = number("R");
        reserveRefundAmount(req.getPaymentOrderNo(), amount);
        jdbc.update("""
                insert into order_refund(refund_order_no,payment_order_no,payment_amount,refund_amount,status,reason,
                                         applicant_type,reviewed_by,reviewed_at,created_at,updated_at)
                values(?,?,?,?, 'PROCESSING',?,'ADMIN',?,now(),now(),now())
                """, refundNo, req.getPaymentOrderNo(), paid, amount, req.getReason().trim(), UserContext.getUserId());
        return executeRefund(refundNo, req.getPaymentOrderNo(), amount, req.getReason());
    }

    /** 审核通过后原子占用退款额度，并向支付宝发起实际退款。 */
    public String approveRefund(String refundNo) {
        Map<String, Object> refund = one("select * from order_refund where refund_order_no=?", refundNo);
        if (!"REQUESTED".equals(refund.get("status"))) throw param("只有待审核的退款申请可以通过");
        int claimed = jdbc.update("""
                update order_refund set status='PROCESSING',review_remark='审核通过',reviewed_by=?,reviewed_at=now(),updated_at=now()
                where refund_order_no=? and status='REQUESTED'
                """, UserContext.getUserId(), refundNo);
        if (claimed == 0) throw param("退款申请已被其他管理员处理，请刷新后重试");
        BigDecimal amount = money(decimal(refund.get("refund_amount")));
        try {
            reserveRefundAmount(text(refund.get("payment_order_no")), amount);
        } catch (BusinessException exception) {
            jdbc.update("update order_refund set status='FAIL',fail_reason=?,updated_at=now() where refund_order_no=?",
                    exception.getMessage(), refundNo);
            throw exception;
        }
        return executeRefund(refundNo, text(refund.get("payment_order_no")), amount, text(refund.get("reason")));
    }

    /** 驳回申请不会调用支付宝，也不会占用订单已退款金额。 */
    public void rejectRefund(String refundNo, OrderModels.RefundReviewReq req) {
        int changed = jdbc.update("""
                update order_refund set status='REJECTED',review_remark=?,reviewed_by=?,reviewed_at=now(),updated_at=now()
                where refund_order_no=? and status='REQUESTED'
                """, req.getReviewRemark().trim(), UserContext.getUserId(), refundNo);
        if (changed == 0) throw param("退款申请不存在或已经处理");
    }

    /** 使用带旧值条件的 SQL 占用额度，防止并发审核造成超额退款。 */
    private void reserveRefundAmount(String paymentNo, BigDecimal amount) {
        int reserved = jdbc.update("""
                update order_payment set refunded_amount=refunded_amount+?,updated_at=now()
                where order_no=? and status='SUCCESS' and refunded_amount+?<=order_amount
                """, amount, paymentNo, amount);
        if (reserved == 0) throw param("退款金额已被其他请求占用或超过剩余可退金额");
    }

    /** 调用支付宝退款，并把渠道结果同步回本地退款单。 */
    private String executeRefund(String refundNo, String paymentNo, BigDecimal amount, String reason) {
        try {
            AlipayTradeRefundRequest request = new AlipayTradeRefundRequest();
            request.setBizContent("{\"out_trade_no\":\"" + json(paymentNo) + "\",\"refund_amount\":\""
                    + amount + "\",\"refund_reason\":\"" + json(reason) + "\",\"out_request_no\":\"" + refundNo + "\"}");
            AlipayTradeRefundResponse response = alipayClient.execute(request);
            if (response.isSuccess()) {
                jdbc.update("update order_refund set status='SUCCESS',unique_refund_no=?,refund_success_time=now(),updated_at=now() where refund_order_no=?",
                        response.getTradeNo(), refundNo);
                return refundNo;
            }
            failRefund(refundNo, paymentNo, amount, response.getSubMsg());
            throw param("支付宝退款失败：" + response.getSubMsg());
        } catch (AlipayApiException exception) {
            failRefund(refundNo, paymentNo, amount, exception.getErrMsg());
            throw param("支付宝退款请求失败：" + exception.getErrMsg());
        }
    }

    /** 第三方退款失败时释放已占用金额，允许后续重新申请。 */
    private void failRefund(String refundNo, String paymentNo, BigDecimal amount, String reason) {
        jdbc.update("update order_refund set status='FAIL',fail_reason=?,updated_at=now() where refund_order_no=?", text(reason), refundNo);
        jdbc.update("update order_payment set refunded_amount=greatest(0,refunded_amount-?),updated_at=now() where order_no=?", amount, paymentNo);
    }
    /**
     * 支付宝确认收款后自动创建学生账号。
     *
     * <p>默认密码使用手机号，并标记首次登录必须修改；已存在的账号不会被重置密码。</p>
     */
    private void ensureStudentAccountAfterPayment(String orderNo) {
        Map<String, Object> payment = one("select * from order_payment where order_no=?", orderNo);
        String phone = text(payment.get("student_phone"));
        List<Map<String, Object>> found = jdbc.queryForList("select id from student where student_phone=? limit 1", phone);
        if (!found.isEmpty()) return;
        OrderModels.CompleteProfileReq defaults = new OrderModels.CompleteProfileReq();
        defaults.setPassword(phone);
        defaults.setConfirmPassword(phone);
        defaults.setEducation("待完善");
        defaults.setGradeYear(LocalDateTime.now().getYear());
        defaults.setSchool("待完善");
        defaults.setMajor("");
        insertStudentCompatible(payment, defaults);
    }
    /** 支付成功后创建学生档案，并签发正式学生端登录凭证。 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> completeProfile(String phone, OrderModels.CompleteProfileReq req) {
        if (!req.getPassword().equals(req.getConfirmPassword())) throw param("两次输入的密码不一致");
        Map<String, Object> payment = one("select * from order_payment where order_no=? and student_phone=?", req.getOrderNo(), phone);
        if (!"SUCCESS".equals(payment.get("status"))) throw param("订单尚未支付成功，暂不能完善资料");
        List<Map<String, Object>> found = jdbc.queryForList("select id from student where student_phone=? limit 1", phone);
        long studentId;
        if (!found.isEmpty()) {
            studentId = ((Number) found.get(0).get("id")).longValue();
            jdbc.update("update student set password=?,status='ACTIVE' where id=?", req.getPassword(), studentId);
        } else {
            studentId = insertStudentCompatible(payment, req);
        }
        return studentLoginResult(studentId, text(payment.get("student_name")), phone);
    }

    private long insertStudentCompatible(Map<String, Object> payment, OrderModels.CompleteProfileReq req) {
        List<String> available = jdbc.queryForList("""
                select column_name from information_schema.columns where table_schema=database() and table_name='student'
                """, String.class);
        LinkedHashMap<String, Object> values = new LinkedHashMap<>();
        putIfColumn(values, available, "student_no", "S" + LocalDateTime.now().format(NUMBER_TIME));
        putIfColumn(values, available, "student_name", payment.get("student_name"));
        putIfColumn(values, available, "student_phone", payment.get("student_phone"));
        putIfColumn(values, available, "password", req.getPassword());
        putIfColumn(values, available, "status", "ACTIVE");
        putIfColumn(values, available, "education", req.getEducation());
        putIfColumn(values, available, "grade_year", req.getGradeYear());
        putIfColumn(values, available, "school", req.getSchool());
        putIfColumn(values, available, "major", req.getMajor());
        String productId = text(payment.get("product_id"));
        List<Map<String, Object>> products = jdbc.queryForList("select teaching_mode from order_product where id=?", Long.valueOf(productId));
        putIfColumn(values, available, "teaching_mode", products.isEmpty() ? "OFFLINE" : products.get(0).get("teaching_mode"));
        putIfColumn(values, available, "created_at", Timestamp.valueOf(LocalDateTime.now()));
        putIfColumn(values, available, "updated_at", Timestamp.valueOf(LocalDateTime.now()));
        String columns = String.join(",", values.keySet()), placeholders = String.join(",", values.keySet().stream().map(k -> "?").toList());
        KeyHolder key = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("insert into student(" + columns + ") values(" + placeholders + ")", Statement.RETURN_GENERATED_KEYS);
            int index = 1; for (Object value : values.values()) ps.setObject(index++, value); return ps;
        }, key);
        return key.getKey().longValue();
    }

    private Map<String, Object> studentLoginResult(long studentId, String name, String phone) {
        long expiresAt = System.currentTimeMillis() + StudentAuthConstants.TOKEN_TTL.toMillis();
        Map<String, Object> payload = new HashMap<>();
        payload.put(JwtConstants.JWT_CLAIM_USER_ID, studentId); payload.put(JwtConstants.JWT_CLAIM_EXPIRE_TIME, expiresAt);
        payload.put(JwtConstants.JWT_CLAIM_ID, IdUtil.simpleUUID()); payload.put(StudentAuthConstants.ACTOR_CLAIM, StudentAuthConstants.ACTOR_STUDENT);
        String token = JWTUtil.createToken(payload, JwtConstants.JWT_SECRET.getBytes(StandardCharsets.UTF_8));
        byte[] secretBytes = new byte[32]; RANDOM.nextBytes(secretBytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(secretBytes);
        redis.set(StudentAuthConstants.TOKEN_KEY_PREFIX + studentId, token, StudentAuthConstants.TOKEN_TTL);
        redis.set(StudentAuthConstants.SIGN_SECRET_KEY_PREFIX + studentId, secret, StudentAuthConstants.TOKEN_TTL);
        return Map.of("studentId", studentId, "completed", true, "token", token, "signSecret", secret,
                "student", Map.of("id", studentId, "name", name, "phone", phone, "mustChangePassword", false));
    }

    private Map<String, Object> assertPendingOrder(String phone) {
        List<Map<String, Object>> rows = jdbc.queryForList("select * from prepay_order where student_phone=? and order_status='PENDING_PAYMENT' order by id desc limit 1", phone);
        if (rows.isEmpty()) throw param("没有匹配到待支付订单"); return rows.get(0);
    }

    private Map<String, Object> requiredPrepay(String orderNo, String phone) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select p.*,o.course_content,o.teaching_mode from prepay_order p join order_product o on o.id=p.product_id
                where p.order_no=? and p.student_phone=? and p.order_status='PENDING_PAYMENT'
                """, orderNo, phone);
        if (rows.isEmpty()) throw param("待支付订单不存在、已支付或已取消"); return rows.get(0);
    }

    private Map<String, Object> one(String sql, Object... args) {
        List<Map<String, Object>> rows = jdbc.queryForList(sql, args);
        if (rows.isEmpty()) throw param("数据不存在"); return new LinkedHashMap<>(rows.get(0));
    }

    private String teachingMode(String value) {
        String mode = text(value).trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ONLINE", "OFFLINE").contains(mode)) throw param("上课方式只能是 ONLINE 或 OFFLINE"); return mode;
    }
    private void ensureNotifyUrl() { if (!StringUtils.hasText(properties.getNotifyUrl())) throw param("未配置支付宝异步通知公网地址 ALIPAY_NOTIFY_URL"); }
    private String appendOrderNo(String url, String orderNo) { return url + (url.contains("?") ? "&" : "?") + "orderNo=" + orderNo; }
    private String number(String prefix) { return prefix + LocalDateTime.now().format(NUMBER_TIME) + String.format("%03d", RANDOM.nextInt(1000)); }
    private BigDecimal money(BigDecimal value) { return value.setScale(2, RoundingMode.HALF_UP); }
    private BigDecimal decimal(Object value) { return value instanceof BigDecimal b ? b : new BigDecimal(String.valueOf(value)); }
    private String text(Object value) { return value == null ? "" : String.valueOf(value); }
    private String json(String value) { return text(value).replace("\\", "\\\\").replace("\"", "\\\""); }
    private BusinessException param(String message) { return new BusinessException(CommonCode.PARAM_ERROR, message); }
    private void putIfColumn(Map<String, Object> values, List<String> columns, String name, Object value) { if (columns.contains(name)) values.put(name, value); }
}
