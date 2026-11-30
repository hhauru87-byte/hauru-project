package com.lzh.models.order;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 订单模块幂等初始化器。
 *
 * <p>仅创建缺失的表和权限编码，不删除、不覆盖既有业务数据。这样开发库和新环境都能直接启动。</p>
 */
@Component
public class OrderModuleInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    public OrderModuleInitializer(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public void run(ApplicationArguments args) {
        createTables();
        createPermissions();
    }

    private void createTables() {
        jdbc.execute("""
                create table if not exists order_product(
                  id bigint not null auto_increment,course_content varchar(1000) not null,
                  teaching_mode varchar(20) not null default 'OFFLINE',price decimal(10,2) not null,
                  created_at datetime not null default current_timestamp,
                  updated_at datetime not null default current_timestamp on update current_timestamp,
                  primary key(id)) engine=InnoDB default charset=utf8mb4 comment='订单产品表'
                """);
        jdbc.execute("""
                create table if not exists prepay_order(
                  id bigint not null auto_increment,order_no varchar(32) not null,student_name varchar(50) not null,
                  student_phone varchar(30) not null,product_id bigint not null,product_amount decimal(10,2) not null,
                  discount_amount decimal(10,2) not null default 0,order_status varchar(30) not null default 'PENDING_PAYMENT',
                  created_at datetime not null default current_timestamp,
                  updated_at datetime not null default current_timestamp on update current_timestamp,
                  primary key(id),unique key uk_order_no(order_no),key idx_student_phone(student_phone),
                  key idx_product_id(product_id),key idx_order_status(order_status))
                  engine=InnoDB default charset=utf8mb4 comment='预支付订单表'
                """);
        jdbc.execute("""
                create table if not exists order_payment(
                  id bigint not null auto_increment,order_no varchar(64) not null,student_phone varchar(30) not null,
                  student_name varchar(50) not null,product_id varchar(64) not null,order_amount decimal(10,2) not null,
                  refunded_amount decimal(10,2) not null default 0,prepay_order_no varchar(32) not null,
                  status varchar(30) not null,unique_order_no varchar(128),pay_success_time datetime,
                  created_at datetime not null default current_timestamp,
                  updated_at datetime not null default current_timestamp on update current_timestamp,
                  primary key(id),unique key uk_order_no(order_no),key idx_student_phone(student_phone),
                  key idx_prepay_order_no(prepay_order_no),key idx_status(status))
                  engine=InnoDB default charset=utf8mb4 comment='支付订单表'
                """);
        jdbc.execute("""
                create table if not exists order_refund(
                  id bigint not null auto_increment,refund_order_no varchar(64) not null,payment_order_no varchar(64) not null,
                  payment_amount decimal(10,2) not null,refund_amount decimal(10,2),status varchar(30) not null,
                  reason varchar(200),applicant_type varchar(20) not null default 'ADMIN',student_id bigint,
                  review_remark varchar(500),reviewed_by bigint,reviewed_at datetime,
                  unique_refund_no varchar(128),fail_reason varchar(500),refund_success_time datetime,
                  created_at datetime not null default current_timestamp,
                  updated_at datetime not null default current_timestamp on update current_timestamp,
                  primary key(id),unique key uk_refund_order_no(refund_order_no),key idx_payment_order_no(payment_order_no),
                  key idx_status(status)) engine=InnoDB default charset=utf8mb4 comment='退款订单表'
                """);
        // 兼容已经创建过旧版退款表的开发数据库，只补字段，不删除任何数据。
        ensureRefundColumns();
    }

    private void ensureRefundColumns() {
        ensureColumn("order_refund", "applicant_type", "varchar(20) not null default 'ADMIN'");
        ensureColumn("order_refund", "student_id", "bigint null");
        ensureColumn("order_refund", "review_remark", "varchar(500) null");
        ensureColumn("order_refund", "reviewed_by", "bigint null");
        ensureColumn("order_refund", "reviewed_at", "datetime null");
    }


    /** MySQL 没有通用的 ADD COLUMN IF NOT EXISTS，先查元数据保证初始化幂等。 */
    private void ensureColumn(String table, String column, String definition) {
        Integer count = jdbc.queryForObject("""
                select count(*) from information_schema.columns
                where table_schema=database() and table_name=? and column_name=?
                """, Integer.class, table, column);
        if (count != null && count == 0) jdbc.execute("alter table " + table + " add column " + column + " " + definition);
    }

    private void createPermissions() {
        upsertPermission(0L, "order", "订单管理", "MENU", null, 40);
        Long root = permissionId("order");
        upsertPermission(root, "order:management", "订单工作台", "MENU", null, 1);
        Long menu = permissionId("order:management");
        List<Object[]> apiPermissions = List.of(
                new Object[]{"order:management:read", "查询订单数据", "GET /api/products,/api/prepayOrders,/api/orders,/api/refundOrders", 1},
                new Object[]{"order:management:write", "维护产品和预支付订单", "POST/PUT /api/products,/api/prepayOrders", 2},
                new Object[]{"order:management:delete", "删除产品和预支付订单", "DELETE /api/products,/api/prepayOrders", 3},
                new Object[]{"order:management:refund", "审核和执行订单退款", "POST /api/refundOrders/create,/api/refundOrders/{refundOrderNo}/approve,/api/refundOrders/{refundOrderNo}/reject", 4});
        for (Object[] item : apiPermissions) upsertPermission(menu, String.valueOf(item[0]), String.valueOf(item[1]),
                "API", String.valueOf(item[2]), (Integer) item[3]);
    }

    private void upsertPermission(Long parentId, String code, String name, String type, String path, int sort) {
        jdbc.update("""
                insert into sys_permission(parent_id,permission_code,permission_name,permission_type,api_path,
                                           sort_num,description,status,created_at,updated_at)
                select ?,?,?,?,?,?,'订单支付模块自动初始化','ENABLED',now(),now()
                where not exists(select 1 from sys_permission where permission_code=?)
                """, parentId, code, name, type, path, sort, code);
    }
    private Long permissionId(String code) { return jdbc.queryForObject("select id from sys_permission where permission_code=?", Long.class, code); }
}
