"""课程管理页面、动态大纲工作台及请求签名的浏览器冒烟测试。"""

import hashlib
import hmac
import json
from pathlib import Path
from urllib.parse import parse_qsl, quote, urlsplit

from playwright.sync_api import sync_playwright

COURSE = {
    "id": 7, "courseName": "Java + AI Agent", "courseDays": 120,
    "teachingMode": "OFFLINE", "materialPath": "D:/course/java-ai",
    "detailCount": 2, "classCount": 1, "teacherCount": 1,
    "createdAt": "2026-08-20T08:00:00", "updatedAt": "2026-08-27T08:00:00",
}
DETAILS = [
    {"id": 71, "courseId": 7, "stageName": "Java 基础", "dayNumber": 1,
     "classContent": "变量、流程控制与面向对象", "createdAt": "2026-08-20T08:00:00", "updatedAt": "2026-08-20T08:00:00"},
    {"id": 72, "courseId": 7, "stageName": "Agent 工程", "dayNumber": 2,
     "classContent": "工具调用与工作流编排", "createdAt": "2026-08-21T08:00:00", "updatedAt": "2026-08-21T08:00:00"},
]
CLASSES = [{
    "id": 14, "classPeriod": "Java-027", "campusId": 1, "campusLocation": "杭州校区",
    "headTeacherId": 8, "headTeacherName": "班主任1", "scheduleCount": 12,
    "firstScheduleDate": "2026-08-01", "lastScheduleDate": "2026-08-12",
}]
TEACHERS = [{
    "id": 9, "teacherName": "老师1", "phone": "13800138000", "classPeriods": "Java-027",
    "stageNames": "Java 基础、Agent 工程", "lessonCount": 12,
}]


def api_response(data=None):
    """生成与后端 ApiResponse 一致的模拟响应。"""
    return json.dumps({"code": 200, "message": "操作成功", "data": data}, ensure_ascii=False)


def verify_signature(request):
    """验证课程接口也经过前端统一 HMAC 请求签名拦截器。"""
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
    """模拟动态权限、课程分页、详情、班级和讲师 RESTful 接口。"""
    request = route.request
    verify_signature(request)
    path = urlsplit(request.url).path
    if path.endswith("/api/access/me"):
        data = {"superAdmin": True, "permissionCodes": []}
    elif path.endswith("/api/courses/7/details"):
        data = DETAILS
    elif path.endswith("/api/courses/7/classes"):
        data = CLASSES
    elif path.endswith("/api/courses/7/teachers"):
        data = TEACHERS
    elif path.endswith("/api/courses/7"):
        data = COURSE
    elif path.endswith("/api/courses"):
        data = {"pageNum": 1, "pageSize": 10, "total": 1, "list": [COURSE]}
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

    # 验证课程列表、桌面宽度和课程统计。
    page.goto("http://127.0.0.1:5173/campus/courses")
    page.wait_for_load_state("networkidle")
    assert page.get_by_text("课程中枢", exact=True).is_visible()
    assert page.get_by_text("Java + AI Agent", exact=True).is_visible()
    assert page.locator(".course-overview").bounding_box()["width"] > 1100

    # 打开大纲工作台，依次验证动态日程、班级和实际讲师面板。
    page.locator(".course-name-cell").click()
    page.wait_for_selector(".course-workbench")
    assert page.get_by_text("课程日程轴", exact=True).is_visible()
    assert page.get_by_text("变量、流程控制与面向对象", exact=True).is_visible()
    page.get_by_role("button", name="关联班级 1").click()
    assert page.get_by_text("Java-027", exact=True).is_visible()
    page.get_by_role("button", name="授课讲师 1").click()
    assert page.get_by_text("老师1", exact=True).is_visible()

    artifact_dir = Path("tests/artifacts")
    artifact_dir.mkdir(parents=True, exist_ok=True)
    page.screenshot(path=str(artifact_dir / "course-management.png"), full_page=True)
    browser.close()

if console_errors:
    raise AssertionError("浏览器控制台错误：" + " | ".join(console_errors))

print("Course UI smoke test passed: signed REST requests, roomy layout and workbench relations.")
