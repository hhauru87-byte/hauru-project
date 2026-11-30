"""课程管理内作业标准与 TOS 预签名直传链路的浏览器冒烟测试。"""

import hashlib
import hmac
import json
from urllib.parse import parse_qsl, quote, urlsplit
from playwright.sync_api import sync_playwright

COURSE = {
    "id": 7, "courseName": "Java + AI Agent", "courseDays": 2,
    "teachingMode": "OFFLINE", "materialPath": "https://example.com",
    "detailCount": 2, "classCount": 0, "teacherCount": 0,
    "createdAt": "2026-08-01T08:00:00", "updatedAt": "2026-08-28T08:00:00",
}
DETAILS = [
    {"id": 71, "courseId": 7, "stageName": "基础阶段", "dayNumber": 1,
     "classContent": "Java 变量与面向对象", "createdAt": "2026-08-01", "updatedAt": "2026-08-01"},
    {"id": 72, "courseId": 7, "stageName": "进阶阶段", "dayNumber": 2,
     "classContent": "集合与异常处理", "createdAt": "2026-08-01", "updatedAt": "2026-08-01"},
]
TEMPLATES = [{
    "id": 91, "courseId": 7, "teachingMode": "OFFLINE", "stageName": None,
    "dayNumber": 1, "contentObjectKey": "course/homework-template/7/20260828/day1.md",
    "contentFileName": "day1-standard.md", "status": "ACTIVE", "remark": "完成基础练习",
    "createdAt": "2026-08-28T08:00:00", "updatedAt": "2026-08-28T08:00:00",
}]
PRESIGN_REQUESTS, CREATE_REQUESTS, TOS_UPLOADS = [], [], []


def api_response(data=None):
    return json.dumps({"code": 200, "message": "操作成功", "data": data}, ensure_ascii=False)


def verify_signature(request):
    """后台接口继续使用项目统一的 HMAC 请求签名。"""
    parsed = urlsplit(request.url)
    path = parsed.path.removeprefix("/yq-admin")
    pairs = [f"{quote(k, safe='-._~')}={quote(v, safe='-._~')}" for k, v in parse_qsl(parsed.query, keep_blank_values=True)]
    body_hash = hashlib.sha256((request.post_data or "").encode()).hexdigest()
    canonical = "\n".join([request.method.upper(), path, "&".join(sorted(pairs)), body_hash,
                            request.headers.get("x-timestamp", ""), request.headers.get("x-nonce", "")])
    expected = hmac.new(b"mock-sign-secret", canonical.encode(), hashlib.sha256).hexdigest()
    assert hmac.compare_digest(expected, request.headers.get("x-sign", ""))


def route_api(route):
    """模拟课程工作台、作业标准和预签名接口。"""
    request = route.request
    verify_signature(request)
    path = urlsplit(request.url).path
    if path.endswith("/api/access/me"):
        data = {"superAdmin": True, "permissionCodes": []}
    elif path.endswith("/api/courses"):
        data = {"pageNum": 1, "pageSize": 10, "total": 1, "list": [COURSE]}
    elif path.endswith("/api/courses/7"):
        data = COURSE
    elif path.endswith("/api/courses/7/details"):
        data = DETAILS
    elif path.endswith("/api/courses/7/classes") or path.endswith("/api/courses/7/teachers"):
        data = []
    elif request.method == "GET" and path.endswith("/api/courses/7/homework-templates"):
        data = TEMPLATES
    elif request.method == "POST" and path.endswith("/api/upload/presign-upload"):
        PRESIGN_REQUESTS.append(json.loads(request.post_data or "{}"))
        data = {"uploadUrl": "https://tos.mock/upload/day2.pdf",
                "objectKey": PRESIGN_REQUESTS[-1]["objectKey"], "expires": 600,
                "headers": {"Content-Type": "application/pdf"}}
    elif request.method == "POST" and path.endswith("/api/courses/7/homework-templates"):
        CREATE_REQUESTS.append(json.loads(request.post_data or "{}"))
        data = 92
    else:
        data = None
    route.fulfill(status=200, content_type="application/json", body=api_response(data))


def route_tos(route):
    """确认 TOS PUT 不携带燕雀后台 Token 和签名头。"""
    request = route.request
    assert request.method == "PUT"
    assert "authorization" not in request.headers and "x-sign" not in request.headers
    assert request.headers.get("content-type") == "application/pdf"
    TOS_UPLOADS.append(request.post_data_buffer)
    route.fulfill(status=200, body="")


with sync_playwright() as playwright:
    browser = playwright.chromium.launch(headless=True, executable_path=r"C:\Program Files\Google\Chrome\Application\chrome.exe")
    context = browser.new_context(viewport={"width": 1680, "height": 1050})
    context.add_init_script("""
        localStorage.setItem('yq_token', 'mock-token');
        localStorage.setItem('yq_sign_secret', 'mock-sign-secret');
    """)
    page = context.new_page()
    console_errors = []
    page.on("console", lambda message: console_errors.append(message.text) if message.type == "error" else None)
    page.route("**/yq-admin/api/**", route_api)
    page.route("https://tos.mock/**", route_tos)

    page.goto("http://127.0.0.1:5173/campus/courses")
    page.wait_for_load_state("networkidle")
    page.get_by_title("作业标准").click()
    page.get_by_role("button", name="作业标准").last.wait_for()
    assert page.get_by_text("课程作业标准", exact=True).is_visible()
    assert page.get_by_text("day1-standard.md", exact=True).is_visible()

    # 第二天上传 PDF，验证“预签名 -> TOS PUT -> 课程级业务新增”。
    page.locator(".homework-course-panel__header button").click()
    page.locator(".homework-standard-form input[type=file]").set_input_files({
        "name": "day2-standard.pdf", "mimeType": "application/pdf", "buffer": b"%PDF-1.4 mock",
    })
    page.get_by_role("button", name="创建标准").click()
    page.get_by_text("作业标准已新增", exact=True).wait_for()
    assert PRESIGN_REQUESTS[0]["objectKey"].startswith("course/homework-template/7/")
    assert PRESIGN_REQUESTS[0]["objectKey"].endswith(".pdf")
    assert len(TOS_UPLOADS) == 1
    assert CREATE_REQUESTS[0]["dayNumber"] == 2
    assert CREATE_REQUESTS[0]["contentFileName"] == "day2-standard.pdf"

    # 独立作业管理不再展示课程标准，只保留真实作业业务边界说明。
    page.goto("http://127.0.0.1:5173/campus/homework")
    page.wait_for_load_state("networkidle")
    assert page.get_by_text("作业标准已经移至课程管理", exact=True).is_visible()

    page.screenshot(path="tests/artifacts/course-homework-standard.png", full_page=True)
    browser.close()

if console_errors:
    raise AssertionError("浏览器控制台错误：" + " | ".join(console_errors))
print("Course homework standard UI smoke test passed: placement, PDF upload and signed API flow.")