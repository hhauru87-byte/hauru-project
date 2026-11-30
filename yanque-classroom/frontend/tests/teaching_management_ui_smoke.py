"""课表管理、老师课表和值班管理三个独立页面的浏览器冒烟测试。"""

import hashlib
import hmac
import json
from pathlib import Path
from urllib.parse import parse_qsl, quote, urlsplit

from playwright.sync_api import sync_playwright

CLASS = {"id": 21, "classPeriod": "Java 2026 第 08 期", "headTeacherId": 8,
         "headTeacherName": "林班主任", "campusId": 1, "campusLocation": "杭州滨江校区",
         "courseId": 7, "courseName": "Java + AI Agent", "teachingMode": "OFFLINE",
         "scheduleCount": 5, "lecturerCount": 1, "dutyCount": 2,
         "firstScheduleDate": "2026-09-01", "lastScheduleDate": "2026-09-06",
         "createdAt": "2026-08-27T08:00:00", "updatedAt": "2026-08-27T09:00:00"}
OPTIONS = {"campuses": [{"id": 1, "name": "杭州滨江校区", "extra": "校区"}],
           "courses": [{"id": 7, "name": "Java + AI Agent", "extra": "OFFLINE"}],
           "headTeachers": [{"id": 8, "name": "林班主任", "extra": "13800000008"}],
           "teachers": [{"id": 9, "name": "周讲师", "extra": "13800000009"},
                        {"id": 10, "name": "陈讲师", "extra": "13800000010"}]}
SCHEDULES = [
    {"id": 1, "classId": 21, "teacherId": 9, "teacherName": "周讲师", "scheduleDate": "2026-09-01", "courseDetailId": 71, "stageName": "Java 基础", "courseContent": "变量与面向对象", "classType": "CLASS"},
    {"id": 2, "classId": 21, "teacherId": 9, "teacherName": "周讲师", "scheduleDate": "2026-09-02", "courseDetailId": 72, "stageName": "Java 基础", "courseContent": "集合与异常处理", "classType": "CLASS"},
    {"id": 3, "classId": 21, "teacherId": None, "teacherName": None, "scheduleDate": "2026-09-03", "courseDetailId": None, "stageName": None, "courseContent": "自习", "classType": "SELF_STUDY"},
    {"id": 4, "classId": 21, "teacherId": None, "teacherName": None, "scheduleDate": "2026-09-04", "courseDetailId": None, "stageName": None, "courseContent": "临时休息", "classType": "REST"},
    {"id": 5, "classId": 21, "teacherId": None, "teacherName": None, "scheduleDate": "2026-09-06", "courseDetailId": None, "stageName": None, "courseContent": "休息", "classType": "REST"},
]
STAGES = [{"stageName": "Java 基础", "firstScheduleDate": "2026-09-01", "lastScheduleDate": "2026-09-02", "lessonCount": 2, "teacherId": 9, "teacherName": "周讲师", "mixedAssignment": False}]
TEACHER_ROWS = [{"teacherId": 9, "teacherName": "周讲师", "teacherDetailList": [
    {"classId": 21, "classPeriod": "Java 2026 第 08 期", "teachingDate": "2026-09-01", "courseContent": "变量与面向对象"},
    {"classId": 21, "classPeriod": "Java 2026 第 08 期", "teachingDate": "2026-09-02", "courseContent": "集合与异常处理"}]}]
TEACHER_SLOTS = [
    {"classId": 21, "classPeriod": "Java 2026 第 08 期", "campusLocation": "杭州滨江校区",
     "scheduleDate": "2026-09-01", "courseDetailId": 71, "stageName": "Java 基础",
     "courseContent": "变量与面向对象", "teacherId": 9, "teacherName": "周讲师"},
    {"classId": 21, "classPeriod": "Java 2026 第 08 期", "campusLocation": "杭州滨江校区",
     "scheduleDate": "2026-09-02", "courseDetailId": 72, "stageName": "Java 基础",
     "courseContent": "集合与异常处理", "teacherId": None, "teacherName": None},
]


def response(data=None):
    return json.dumps({"code": 200, "message": "操作成功", "data": data}, ensure_ascii=False)


def verify_signature(request):
    parsed = urlsplit(request.url)
    pairs = [f"{quote(k, safe='-._~')}={quote(v, safe='-._~')}" for k, v in parse_qsl(parsed.query, keep_blank_values=True)]
    body_hash = hashlib.sha256((request.post_data or "").encode()).hexdigest()
    canonical = "\n".join([request.method.upper(), parsed.path.removeprefix("/yq-admin"),
                            "&".join(sorted(pairs)), body_hash,
                            request.headers.get("x-timestamp", ""), request.headers.get("x-nonce", "")])
    expected = hmac.new(b"mock-sign-secret", canonical.encode(), hashlib.sha256).hexdigest()
    assert hmac.compare_digest(expected, request.headers.get("x-sign", ""))


def route_api(route):
    request = route.request
    verify_signature(request)
    path = urlsplit(request.url).path
    if path.endswith("/api/access/me"):
        data = {"superAdmin": True, "permissionCodes": []}
    elif path.endswith("/api/classes/options"):
        data = OPTIONS
    elif path.endswith("/api/classes/21/schedules/2026-09-04") and request.method == "PUT":
        data = {"totalCount": 5, "classCount": 2, "selfStudyCount": 2, "restCount": 1, "holidayCount": 0, "firstScheduleDate": "2026-09-01", "lastScheduleDate": "2026-09-07"}
    elif path.endswith("/api/classes/21/schedules"):
        data = SCHEDULES
    elif path.endswith("/api/classes/21/stages"):
        data = STAGES
    elif path.endswith("/api/classes"):
        data = {"pageNum": 1, "pageSize": 100, "total": 1, "list": [CLASS]}
    elif path.endswith("/api/teacher-schedules/slots"):
        data = TEACHER_SLOTS
    elif path.endswith("/api/classes/21/schedules/2026-09-02/teacher") and request.method == "PUT":
        TEACHER_SLOTS[1]["teacherId"] = 10
        TEACHER_SLOTS[1]["teacherName"] = "陈讲师"
        TEACHER_ROWS.append({"teacherId": 10, "teacherName": "陈讲师", "teacherDetailList": [
            {"classId": 21, "classPeriod": "Java 2026 第 08 期", "teachingDate": "2026-09-02", "courseContent": "集合与异常处理"}]})
        data = None
    elif path.endswith("/api/teacher-schedules"):
        data = TEACHER_ROWS
    elif path.endswith("/api/duties/daily"):
        data = {"dutyDate": "2026-09-03", "classDutyList": [{"id": 5, "classId": 21,
            "classPeriod": "Java 2026 第 08 期", "campusId": 1, "campusLocation": "杭州滨江校区",
            "teacherId": 9, "teacherName": "周讲师", "scheduleType": "SELF_STUDY",
            "dutyType": "SELF_STUDY_CLASS", "startTime": "09:00", "endTime": "18:00", "remark": None}],
            "campusDutyList": [{"id": 6, "classId": None, "classPeriod": None, "campusId": 1,
            "campusLocation": "杭州滨江校区", "teacherId": 10, "teacherName": "陈讲师",
            "scheduleType": "SELF_STUDY", "dutyType": "EVENING_STUDY_CAMPUS",
            "startTime": "21:00", "endTime": "22:30", "remark": None}]}
    elif path.endswith("/api/duties"):
        data = {"pageNum": 1, "pageSize": 10, "total": 1, "list": [{"id": 5,
            "classId": 21, "classPeriod": "Java 2026 第 08 期", "campusId": 1,
            "campusLocation": "杭州滨江校区", "teacherId": 9, "teacherName": "周讲师",
            "dutyDate": "2026-09-03", "dutyType": "SELF_STUDY_CLASS", "startTime": "09:00",
            "endTime": "18:00", "remark": None, "createdAt": "2026-08-27T08:00:00",
            "updatedAt": "2026-08-27T08:00:00"}]}
    else:
        data = None
    route.fulfill(status=200, content_type="application/json", body=response(data))


with sync_playwright() as playwright:
    browser = playwright.chromium.launch(headless=True, executable_path=r"C:\Program Files\Google\Chrome\Application\chrome.exe")
    context = browser.new_context(viewport={"width": 1680, "height": 1050})
    context.add_init_script("localStorage.setItem('yq_token','mock-token');localStorage.setItem('yq_sign_secret','mock-sign-secret');")
    page = context.new_page()
    errors = []
    page.on("console", lambda message: errors.append(message.text) if message.type == "error" else None)
    page.route("**/yq-admin/api/**", route_api)

    page.goto("http://127.0.0.1:5173/campus/schedules")
    page.wait_for_load_state("networkidle")
    assert page.get_by_text("课表调度台", exact=True).is_visible()
    assert page.get_by_text("阶段讲师分配", exact=True).is_visible()
    # 进入九月：周日只能显示固定规则，普通周五休息日则提供课程前移入口。
    next_month = page.locator(".calendar-panel nav button").nth(2)
    next_month.click()
    assert page.get_by_text("2026年9月", exact=True).is_visible()
    page.locator('[data-date="2026-09-06"]').click()
    assert page.get_by_text("周日固定休息日", exact=True).is_visible()
    assert page.get_by_role("button", name="插入额外课程并顺延").count() == 0
    page.locator('[data-date="2026-09-04"]').click()
    assert page.get_by_role("button", name="上课", exact=True).is_visible()
    assert page.get_by_role("button", name="自习", exact=True).is_visible()
    assert page.get_by_role("button", name="休息", exact=True).is_visible()
    assert page.get_by_role("button", name="插入额外课程并顺延").is_visible()
    page.once("dialog", lambda dialog: dialog.accept())
    with page.expect_request("**/api/classes/21/schedules/2026-09-04") as request_info:
        page.get_by_role("button", name="自习", exact=True).click()
    assert json.loads(request_info.value.post_data) == {"classType": "SELF_STUDY"}

    # 再前进到十月，确认没有课表记录的日期也会显示节日。
    next_month.click()
    assert page.get_by_text("2026年10月", exact=True).is_visible()
    assert page.get_by_text("国庆节", exact=True).is_visible()

    page.goto("http://127.0.0.1:5173/campus/teacher-schedules")
    page.wait_for_load_state("networkidle")
    assert page.get_by_text("老师课表", exact=True).last.is_visible()
    date_inputs = page.locator('.teaching-toolbar input[type="date"]')
    date_inputs.nth(0).fill("2026-09-01")
    date_inputs.nth(1).fill("2026-09-30")
    page.get_by_role("button", name="查询并刷新").click()
    page.wait_for_load_state("networkidle")
    assert page.get_by_text("Java 2026 第 08 期", exact=True).first.is_visible()
    assert page.get_by_text("课程讲师分配", exact=True).is_visible()
    pending = page.locator(".teacher-assignment-list article").filter(has_text="2026-09-02")
    pending.locator("select").select_option("10")
    page.once("dialog", lambda dialog: dialog.accept())
    with page.expect_request("**/api/classes/21/schedules/2026-09-02/teacher") as assignment_request:
        pending.get_by_role("button", name="确认分配").click()
    assert json.loads(assignment_request.value.post_data) == {"teacherId": 10}
    refreshed_teacher = page.locator(".teacher-timeline-card").get_by_text("陈讲师", exact=True)
    refreshed_teacher.wait_for(state="visible")
    assert refreshed_teacher.is_visible()

    page.goto("http://127.0.0.1:5173/campus/duties")
    page.wait_for_load_state("networkidle")
    assert page.get_by_text("值班管理", exact=True).last.is_visible()
    assert page.get_by_text("班级值班", exact=True).is_visible()
    assert page.get_by_text("校区统一值班", exact=True).first.is_visible()

    artifact = Path("tests/artifacts/teaching-management.png")
    artifact.parent.mkdir(parents=True, exist_ok=True)
    page.screenshot(path=str(artifact), full_page=True)
    browser.close()

if errors:
    raise AssertionError("浏览器控制台错误：" + " | ".join(errors))
print("Teaching management UI smoke test passed: schedule, teacher timeline and daily duty pages.")
