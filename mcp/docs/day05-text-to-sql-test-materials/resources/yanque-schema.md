# 燕雀教学业务数据库结构

## 数据库范围

数据库名称为 `yanque-12`。本 Resource 只列出课堂 Text-to-SQL 可以使用的业务表和安全字段。

严禁查询以下信息：

```text
student.password
任何手机号字段
student.resume_text
任何对象存储 Key、文件地址或支付渠道流水号
```

## 核心关联关系

```text
student.class_id -> sys_class.id
sys_class.campus_id -> sys_campus.id
sys_class.course_id -> sys_course.id

student_product.student_id -> student.id
student_product.product_id -> order_product.id（字段类型不同，关联时需要转换类型）
order_payment.product_id -> order_product.id（字段类型不同，关联时需要转换类型）
course_video.course_id -> sys_course.id
student_video_progress.student_id -> student.id
student_video_progress.video_id -> course_video.id

homework.class_id -> sys_class.id
homework_submission.homework_id -> homework.id
homework_submission.student_id -> student.id
homework_submission.class_id -> sys_class.id

student_exam_record.exam_id -> exam.id
student_exam_record.student_id -> student.id

order_refund.payment_order_no -> order_payment.order_no

dorm_building.campus_id -> sys_campus.id
dorm_room.building_id -> dorm_building.id
dorm_bed.room_id -> dorm_room.id
dorm_bed.current_student_id -> student.id
student_dorm.student_id -> student.id
student_dorm_bill.student_id -> student.id
student_dorm_bill.dorm_id -> student_dorm.id

student_learning_plan.student_id -> student.id
student_learning_plan.course_id -> sys_course.id
student_learning_calendar.plan_id -> student_learning_plan.id
student_learning_calendar.student_id -> student.id
student_followup_record.student_id -> student.id
student_followup_record.learning_plan_id -> student_learning_plan.id
```

特别注意：`order_product.id` 是销售产品 ID，`sys_course.id` 是教学课程 ID。两者虽然当前测试数据都使用 900001、900002 这样的编号，但业务含义不同，不得直接关联。学生与教学课程应通过 `student_learning_plan.course_id` 关联。

## 学生与班级

### student

学生主表。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| id | bigint | 学生 ID |
| student_no | varchar | 学号 |
| student_name | varchar | 学生姓名 |
| gender | varchar | `MALE` 男、`FEMALE` 女 |
| education | varchar | 学历 |
| grade_year | int | 届数 |
| school | varchar | 学校 |
| major | varchar | 专业 |
| teaching_mode | varchar | `ONLINE` 线上、`OFFLINE` 线下 |
| class_id | bigint | 线下班级 ID，线上学生可能为空 |
| student_tag | varchar | 学生标签 |
| status | varchar | `ACTIVE` 启用、`INACTIVE` 停用 |
| created_at | datetime | 学生记录创建时间，本资料将其作为入学统计时间 |

### sys_class

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| id | bigint | 班级 ID |
| class_period | varchar | 班级期数名称 |
| campus_id | bigint | 校区 ID |
| course_id | bigint | 课程 ID |

### sys_campus

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| id | bigint | 校区 ID |
| campus_location | varchar | 校区名称或地点 |

### sys_course

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| id | bigint | 课程 ID |
| course_name | varchar | 课程名称 |
| course_days | int | 课程天数 |
| teaching_mode | varchar | `ONLINE` 或 `OFFLINE` |

## 视频学习

### order_product、student_product

| 表 | 核心字段 | 含义 |
| --- | --- | --- |
| order_product | id、course_content、teaching_mode、price | 对外销售的产品 |
| student_product | student_id、product_id、source_order_no、status | 学生已购买的产品 |

产品和课程不是同一业务对象。当前表结构中没有正式的“产品对应课程”关系表，因此不能用 `student_product.product_id = sys_course.id` 推导学生所学课程。

### course_video

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| id | bigint | 视频 ID |
| course_id | bigint | 所属课程 ID |
| title | varchar | 视频标题 |
| duration_seconds | int | 视频总时长，秒 |
| sort_order | int | 课程内顺序 |
| status | varchar | `ACTIVE` 生效、`INACTIVE` 停用 |

### student_video_progress

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| student_id | bigint | 学生 ID |
| video_id | bigint | 视频 ID |
| watched_seconds | int | 已观看秒数 |
| duration_seconds | int | 视频总时长，秒 |
| progress_percent | int | 进度百分比 |
| completed | char | `Y` 完成、`N` 未完成 |
| last_watch_time | datetime | 最后观看时间 |

## 作业

### homework

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| id | bigint | 作业 ID |
| title | varchar | 作业标题 |
| class_id | bigint | 班级 ID |
| homework_date | date | 作业日期 |
| class_content | varchar | 课程内容 |
| start_time | datetime | 开始时间 |
| deadline | datetime | 截止时间 |

### homework_submission

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| id | bigint | 提交 ID |
| homework_id | bigint | 作业 ID |
| student_id | bigint | 学生 ID |
| class_id | bigint | 班级 ID |
| submit_time | datetime | 提交时间 |
| late_submitted | tinyint | `1` 逾期、`0` 未逾期 |
| teacher_remark | varchar | 老师批注 |
| score | int | 分数，未批改时为 `NULL` |

## 考试

### exam

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| id | bigint | 考试 ID |
| class_id | bigint | 班级 ID |
| start_time | datetime | 考试开放时间 |
| end_time | datetime | 考试截止时间 |
| duration_minutes | int | 答题时长 |

### student_exam_record

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| exam_id | bigint | 考试 ID |
| student_id | bigint | 学生 ID |
| status | varchar | `IN_PROGRESS`、`SUBMITTED`、`TIMEOUT` |
| grading_status | varchar | `PENDING`、`GRADING`、`COMPLETED` |
| score | decimal | 分数，未完成批改时为空 |
| submit_time | datetime | 实际交卷时间 |

## 支付与退款

### order_payment

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| order_no | varchar | 支付订单号 |
| student_name | varchar | 学生姓名，仅用于课堂样例展示 |
| product_id | varchar | 产品 ID |
| order_amount | decimal | 订单支付金额 |
| refunded_amount | decimal | 已申请退款金额，包含处理中和成功金额 |
| status | varchar | `SUCCESS` 成功、`PROCESSING` 处理中等 |
| pay_success_time | datetime | 支付成功时间 |

### order_refund

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| refund_order_no | varchar | 退款订单号 |
| payment_order_no | varchar | 原支付订单号 |
| payment_amount | decimal | 原支付金额 |
| refund_amount | decimal | 退款金额 |
| status | varchar | `INIT`、`PROCESSING`、`SUCCESS`、`FAIL`、`CLOSED` |
| reason | varchar | 退款原因 |
| refund_success_time | datetime | 退款成功时间 |

## 宿舍

### dorm_building、dorm_room、dorm_bed

| 表 | 核心字段 | 含义 |
| --- | --- | --- |
| dorm_building | id、campus_id、building_name、gender_type、status | 宿舍楼栋 |
| dorm_room | id、building_id、room_no、capacity、room_type、status | 宿舍房间 |
| dorm_bed | id、room_id、bed_no、status、current_student_id | 床位及占用状态 |

床位状态为 `FREE`、`OCCUPIED`、`LOCKED`。只有 `FREE` 才算可分配床位。

### student_dorm

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| id | bigint | 宿舍分配 ID |
| student_id | bigint | 学生 ID |
| campus_name | varchar | 校区名称快照 |
| building_name | varchar | 楼栋名称快照 |
| room_no | varchar | 房间号 |
| bed_no | varchar | 床位号 |
| check_in_status | varchar | `ASSIGNED`、`CHECKED_IN`、`CHECKED_OUT` |
| check_in_date | date | 入住日期 |

### student_dorm_bill

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| student_id | bigint | 学生 ID |
| student_name | varchar | 学生姓名 |
| dorm_id | bigint | 宿舍分配 ID |
| bill_title | varchar | 账单标题 |
| fee_type | varchar | `DORM_FEE`、`WATER_ELECTRIC` |
| payable_amount | decimal | 应缴金额 |
| paid_amount | decimal | 已缴金额 |
| status | varchar | `UNPAID`、`PAYING`、`PAID`、`CLOSED` |
| due_date | datetime | 缴费截止时间 |

## 线上学习与回访

| 表 | 核心字段 | 含义 |
| --- | --- | --- |
| student_learning_plan | id、student_id、course_id、start_date、status | 线上学习计划，状态为 `ACTIVE` 或 `CANCELED` |
| student_learning_calendar | plan_id、student_id、study_date、stage_name、day_index、status | 每日学习计划，状态为 `TODO` 或 `DONE` |
| student_followup_record | student_id、learning_plan_id、student_tag、due_date、status、followup_content | 回访记录，状态为 `NEED_FOLLOWUP`、`FOLLOWED` 或 `CANCELED` |
