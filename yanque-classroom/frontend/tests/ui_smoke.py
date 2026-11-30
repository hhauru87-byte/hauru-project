import hashlib
import hmac
import json
import os
from pathlib import Path
from urllib.parse import parse_qsl, quote, urlsplit

from playwright.sync_api import sync_playwright

ARTIFACTS = Path(__file__).parent / "artifacts"
ARTIFACTS.mkdir(exist_ok=True)

USER = {
    "id": 1,
    "username": "admin",
    "password": None,
    "nickname": "凌舟",
    "realName": "林舟",
    "phone": "13800138000",
    "email": "admin@yanque.cn",
    "unionId": "on_demo_union_id",
    "status": "ACTIVE",
    "createdAt": "2026-08-25T08:00:00.000+00:00",
    "updatedAt": "2026-08-25T08:00:00.000+00:00",
}


def api_response(data=None, message="操作成功"):
    return json.dumps({"code": 200, "message": message, "data": data}, ensure_ascii=False)


def verify_signature(request):
    parsed = urlsplit(request.url)
    path = parsed.path.removeprefix("/yq-admin")
    query_pairs = [
        f"{quote(key, safe='-._~')}={quote(value, safe='-._~')}"
        for key, value in parse_qsl(parsed.query, keep_blank_values=True)
    ]
    canonical_query = "&".join(sorted(query_pairs))
    body_hash = hashlib.sha256((request.post_data or "").encode()).hexdigest()
    timestamp = request.headers.get("x-timestamp", "")
    nonce = request.headers.get("x-nonce", "")
    canonical = "\n".join([
        request.method.upper(), path, canonical_query,
        body_hash, timestamp, nonce,
    ])
    expected = hmac.new(
        b"mock-sign-secret", canonical.encode(), hashlib.sha256,
    ).hexdigest()

    assert len(timestamp) == 13
    assert len(nonce) == 32
    assert hmac.compare_digest(expected, request.headers.get("x-sign", ""))



def find_browser_executable():
    override = os.getenv("PLAYWRIGHT_BROWSER_PATH")
    candidates = [
        override,
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    ]
    for candidate in candidates:
        if candidate and Path(candidate).is_file():
            return candidate
    raise RuntimeError(
        "未找到 Chrome/Edge，请安装浏览器或设置 PLAYWRIGHT_BROWSER_PATH"
    )

def route_api(route):
    request = route.request
    url = request.url.split("?")[0]
    if not (request.method == "POST" and url.endswith("/api/sysUser/login")):
        verify_signature(request)
    if request.method == "GET" and url.endswith("/api/sysUser"):
        data = {"pageNum": 1, "pageSize": 10, "total": 1, "list": [USER]}
    elif request.method == "GET" and url.endswith("/api/sysUser/1"):
        data = USER
    elif request.method == "POST" and url.endswith("/api/sysUser/login"):
        data = {"token": "mock-token", "signSecret": "mock-sign-secret"}
    elif request.method == "POST":
        data = 2
    else:
        data = None
    route.fulfill(status=200, content_type="application/json", body=api_response(data))


with sync_playwright() as p:
    browser = p.chromium.launch(
        headless=True,
        executable_path=find_browser_executable(),
    )
    console_errors = []

    context = browser.new_context(viewport={"width": 1440, "height": 960})
    page = context.new_page()
    page.on("console", lambda msg: console_errors.append(msg.text) if msg.type == "error" else None)
    page.route("**/yq-admin/api/sysUser**", route_api)
    page.goto("http://127.0.0.1:5173/login")
    page.wait_for_load_state("networkidle")
    assert page.title() == "燕雀 · 管理台"
    assert page.get_by_text("管理员登录", exact=True).is_visible()
    assert page.get_by_placeholder("请输入登录用户名").is_visible()
    page.screenshot(path=str(ARTIFACTS / "login-desktop.png"), full_page=True)
    context.close()

    context = browser.new_context(viewport={"width": 1440, "height": 960})
    context.add_init_script("""
        localStorage.setItem('yq_token', 'mock-token');
        localStorage.setItem('yq_sign_secret', 'mock-sign-secret');
    """)
    page = context.new_page()
    page.on("console", lambda msg: console_errors.append(msg.text) if msg.type == "error" else None)
    page.route("**/yq-admin/api/sysUser**", route_api)
    page.goto("http://127.0.0.1:5173/system/users")
    page.wait_for_load_state("networkidle")
    assert page.get_by_text("用户名册", exact=True).is_visible()
    assert page.get_by_text("凌舟", exact=True).is_visible()
    assert page.get_by_text("@admin · ID 1", exact=True).is_visible()
    page.get_by_role("button", name="新增用户").click()
    assert page.get_by_text("新增系统用户", exact=True).is_visible()
    page.get_by_placeholder("例如：lingzhou").fill("new-admin")
    page.get_by_placeholder("请输入初始密码").fill("123456")
    page.get_by_role("button", name="取消").last.click()
    page.screenshot(path=str(ARTIFACTS / "users-desktop.png"), full_page=True)
    context.close()

    context = browser.new_context(viewport={"width": 390, "height": 844})
    page = context.new_page()
    page.route("**/yq-admin/api/sysUser**", route_api)
    page.goto("http://127.0.0.1:5173/login")
    page.wait_for_load_state("networkidle")
    assert page.get_by_text("管理员登录", exact=True).is_visible()
    page.screenshot(path=str(ARTIFACTS / "login-mobile.png"), full_page=True)
    context.close()

    browser.close()

if console_errors:
    raise AssertionError("Browser console errors: " + " | ".join(console_errors))

print("UI smoke test passed: login, user list, drawer, desktop and mobile layouts.")
