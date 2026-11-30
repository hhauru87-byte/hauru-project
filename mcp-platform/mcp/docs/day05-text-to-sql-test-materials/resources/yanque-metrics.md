# 燕雀教学业务指标口径

## 启用学生数

只统计 `student.status = 'ACTIVE'` 的学生。

## 入学学生数

当前测试库没有独立的入学时间字段，统一使用 `student.created_at` 作为入学统计时间。不得改用 `updated_at`。

## 班级在读人数

统计指定班级中 `student.status = 'ACTIVE'` 的学生数量。

## 作业提交人数与提交率

```text
提交人数 = 指定作业在 homework_submission 中去重后的 student_id 数量
应交人数 = 该作业所属班级中 ACTIVE 学生数量
提交率 = 提交人数 / 应交人数 * 100%
```

未提交学生通过“班级启用学生减去已提交学生”得到。`score IS NULL` 表示尚未批改，不应当按 0 分参与平均分计算。

## 作业平均分

只计算 `homework_submission.score IS NOT NULL` 的记录，MySQL `AVG(score)` 默认忽略 `NULL`。

## 视频完成数

只统计 `course_video.status = 'ACTIVE'` 的视频。学生完成视频要求 `student_video_progress.completed = 'Y'`。

统计某个学生某门课程的整体平均进度时，课程内缺失的进度记录按 0 处理。

## 考试平均分

只统计同时满足以下条件的考试记录：

```text
student_exam_record.status = 'SUBMITTED'
student_exam_record.grading_status = 'COMPLETED'
student_exam_record.score IS NOT NULL
```

## 支付总额

支付总额只统计 `order_payment.status = 'SUCCESS'` 的 `order_amount`。

## 成功退款金额

成功退款金额只统计 `order_refund.status = 'SUCCESS'` 的 `refund_amount`。

不要直接把 `order_payment.refunded_amount` 当作成功退款金额，因为该字段同时包含退款处理中和退款成功的申请金额。

## 实际净收金额

```text
实际净收金额 = 支付成功订单金额合计 - 退款成功金额合计
```

支付订单和退款订单通过 `order_payment.order_no = order_refund.payment_order_no` 关联。

## 可分配床位数

只统计：

```text
dorm_building.status = 'ENABLED'
dorm_room.status = 'ENABLED'
dorm_bed.status = 'FREE'
```

`LOCKED` 床位不能算作可分配床位。

## 宿舍待缴金额

只统计状态为 `UNPAID` 或 `PAYING` 的账单：

```text
待缴金额 = payable_amount - paid_amount
```

## 待回访学生数

只统计 `student_followup_record.status = 'NEED_FOLLOWUP'` 的记录。

判断逾期回访时使用 `due_date < CURRENT_DATE()`。

