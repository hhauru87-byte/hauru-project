"""班级管理、教学团队、课表和值班工作台的浏览器冒烟测试。"""

import hashlib
import hmac
import json
from pathlib import Path
from urllib.parse import parse_qsl, quote, urlsplit

from playwright.sync_api import sync_playwright

CLASS_RECORD = {
    "id": 21, "classPeriod": "Java 2026 第 08 期",
    "headTeacherId": 8, "headTeacherName": "林班主任",
    "campusId": 1, "campusLocation": "杭州滨江校区",
    "courseId": 7, "courseName": "Java + AI Agent", "teachingMode": "OFFLINE",
    "scheduleCount": 3, "lecturerCount": 1, "dutyCount": 1,
    "firstScheduleDate": "2026-09-01", "lastScheduleDate": "2026-09-04",
    "createdAt": "2026-08-27T08:00:00", "updatedAt": "2026-08-27T09:00:00",
}
OPTIONS = {
    "campuses": [{"id": 1, "name": "杭州滨江校区", "extra": "校区"}],
    "courses": [{"id": 7, "name": "Java + AI Agent", "extra": "OFFLINE"}],
    "headTeachers": [{"id": 8, "name": "林班主任", "extra": "13800000008"}],
    "teachers": [
        {"id": 9, "name": "周讲师", "extra": "13800000009"},
        {"id": 10, "name": "陈讲师", "extra": "13800000010"},
    ],
}
SCHEDULES = [
    {"id": 1, "classId": 21, "teacherId": 9, "teacherName": "周讲师", "scheduleDate": "2026-09-01", "courseDetailId": 71, "stageName": "Java 基础", "courseContent": "变量与面向对象", "classType": "CLASS"},
    {"id": 2, "classId": 21, "teacherId": 9, "teacherName": "周讲师", "scheduleDate": "2026-09-02", "courseDetailId": 72, "stageName": "Java 基础", "courseContent": "集合与异常处理", "classType": "CLASS"},
    {"id": 3, "classId": 21, "teacherId": None, "teacherName": None, "scheduleDate": "2026-09-04", "courseDetailId": None, "stageName": "项目阶段", "courseContent": "项目预备日", "classType": "REST"},
]
STAGES = [
    {"stageName": "Java 基础", "firstScheduleDate": "2026-09-01", "lastScheduleDate": "2026-09-02", "lessonCount": 2, "teacherId": 9, "teacherName": "周讲师", "mixedAssignment": False},
    {"stageName": "项目阶段", "firstScheduleDate": "2026-09-04", "lastScheduleDate": "2026-09-04", "lessonCount": 1, "teacherId": None, "teacherName": None, "mixedAssignment": False},
]
LECTURERS = [{"id": 9, "teacherName": "周讲师", "phone": "13800000009", "stageNames": "Java 基础", "lessonCount": 2}]
DUTIES = [{"id": 6, "classId": 21, "campusId": 1, "teacherId": 9, "teacherName": "周讲师", "dutyDate": "2026-09-03", "dutyType": "SELF_STUDY_CLASS", "startTime": "09:00", "endTime": "18:00", "remark": "跟进练习", "createdAt": "2026-08-27T08:00:00", "updatedAt": "2026-08-27T08:00:00"}]
ADJUST_REQUESTS = []
BATCH_STAGE_REQUESTS = []


def api_response(data=None):
    """生成与后端统一响应结构一致的 JSON。"""
    return json.dumps({"code": 200, "message": "操作成功", "data": data}, ensure_ascii=False)


def verify_signature(request):
    """验证班级接口仍经过统一 HMAC 请求签名。"""
    parsed = urlsplit(request.url)
    path = parsed.path.removeprefix("/yq-admin")
    pairs = [
        f"{quote(key, safe='-._~')}={quote(value, safe='-._~')}"
        for key, value in parse_qsl(parsed.query, keep_blank_values=True)
    ]
    body_hash = hashlib.sha256((request.post_data or "").encode()).hexdigest()
    canonical = "\n".join([
        request.method.upper(), path, "&".join(sorted(pairs)), body_hash,
        request.headers.get("x-timestamp", ""), request.headers.get("x-nonce", ""),
    ])
    expected = hmac.new(b"mock-sign-secret", canonical.encode(), hashlib.sha256).hexdigest()
    assert hmac.compare_digest(expected, request.headers.get("x-sign", ""))


def route_api(route):
    """模拟动态权限及班级 RESTful 资源接口。"""
    request = route.request
    verify_signature(request)
    path = urlsplit(request.url).path
    if request.method == "PUT" and path.endswith("/api/classes/21/stages/teachers"):
        # 记录批量分配，确保“全部保存”只发送一次原子请求。
        BATCH_STAGE_REQUESTS.append(json.loads(request.post_data or "{}"))
        data = None
    elif request.method == "PUT" and path.endswith("/api/classes/21/schedules/2026-09-04"):
        # 记录动态调整请求，验证前端使用 RESTful 子资源地址和约定的请求体。
        ADJUST_REQUESTS.append(json.loads(request.post_data or "{}"))
        data = {"classId": 21, "scheduleCount": 3, "classLessonCount": 3,
                "firstScheduleDate": "2026-09-01", "lastScheduleDate": "2026-09-04"}
    elif path.endswith("/api/access/me"):
        data = {"superAdmin": True, "permissionCodes": []}
    elif path.endswith("/api/classes/options"):
        data = OPTIONS
    elif path.endswith("/api/classes/21/teachers"):
        data = LECTURERS
    elif path.endswith("/api/classes/21/stages"):
        data = STAGES
    elif path.endswith("/api/classes/21/schedules"):
        data = SCHEDULES
    elif path.endswith("/api/classes/21/duties"):
        data = DUTIES
    elif path.endswith("/api/classes/21"):
        data = CLASS_RECORD
    elif path.endswith("/api/classes"):
        data = {"pageNum": 1, "pageSize": 10, "total": 1, "list": [CLASS_RECORD]}
    else:
        data = None
    route.fulfill(status=200, content_type="application/json", body=api_response(data))


with sync_playwright() as playwright:
    browser = playwright.chromium.launch(
        headless=True,
        executable_path=r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    )
    context = browser.new_context(viewport={"width": 1680, "height": 1050})
    context.add_init_script("""
        localStorage.setItem('yq_token', 'mock-token');
        localStorage.setItem('yq_sign_secret', 'mock-sign-secret');
    """)
    page = context.new_page()
    console_errors = []
    page.on("console", lambda message: console_errors.append(message.text) if message.type == "error" else None)
    page.route("**/yq-admin/api/**", route_api)

    # 验证班级列表、宽屏布局和主关系展示。
    page.goto("http://127.0.0.1:5173/campus/classes")
    page.wait_for_load_state("networkidle")
    assert page.get_by_text("班级航图", exact=True).is_visible()
    assert page.get_by_text("Java 2026 第 08 期", exact=True).is_visible()
    assert page.locator(".class-table").get_by_text("杭州滨江校区", exact=True).is_visible()
    assert page.locator(".class-overview").bounding_box()["width"] > 1100

    # 打开工作台，依次验证教学团队、课表和值班三个子资源页签。
    page.locator(".class-name-cell").click()
    page.wait_for_selector(".class-workbench")
    assert page.get_by_text("按课程阶段分配讲师", exact=True).is_visible()
    assert page.get_by_text("周讲师", exact=True).first.is_visible()

    # 为未分配阶段选择讲师后一次性保存，逐条保存按钮仍然保留。
    stage_rows = page.locator(".class-stage-list article")
    stage_rows.nth(1).locator("select").select_option("10")
    page.once("dialog", lambda dialog: dialog.accept())
    with page.expect_request("**/api/classes/21/stages/teachers"):
        page.get_by_role("button", name="全部保存", exact=True).click()
    assert BATCH_STAGE_REQUESTS == [{"assignments": [
        {"stageName": "Java 基础", "teacherId": 9},
        {"stageName": "项目阶段", "teacherId": 10},
    ]}]

    page.get_by_role("button", name="课表生成 3").click()
    assert page.get_by_text("变量与面向对象", exact=True).is_visible()

    # 周四是自习日，前端立即提示且不允许作为第一天上课日期。
    first_date_input = page.locator('.class-schedule-builder input[type="date"]')
    first_date_input.fill("2026-09-03")
    assert page.get_by_text("周四是自习日，不能作为第一天上课日期", exact=True).is_visible()

    # 将普通休息日改为上课，验证确认对话框、RESTful PUT 和请求体。
    page.on("dialog", lambda dialog: dialog.accept())
    third_schedule = page.locator(".class-schedule-grid article").nth(2)
    third_schedule.get_by_label("调整课表类型").select_option("CLASS")
    third_schedule.get_by_role("button", name="应用").click()
    page.wait_for_timeout(300)
    assert ADJUST_REQUESTS == [{"classType": "CLASS"}]

    page.get_by_role("button", name="班级值班 1").click()
    assert page.get_by_text("跟进练习", exact=True).is_visible()

    artifact_dir = Path("tests/artifacts")
    artifact_dir.mkdir(parents=True, exist_ok=True)
    page.screenshot(path=str(artifact_dir / "class-management.png"), full_page=True)
    browser.close()

if console_errors:
    raise AssertionError("浏览器控制台错误：" + " | ".join(console_errors))

print("Class UI smoke test passed: signed REST requests, date restrictions and dynamic schedule adjustment.")
