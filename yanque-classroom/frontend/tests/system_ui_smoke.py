"""角色与权限管理页面的浏览器冒烟测试。"""

import hashlib
import hmac
import json
from pathlib import Path
from urllib.parse import parse_qsl, quote, urlsplit

from playwright.sync_api import sync_playwright

ROLE = {
    "id": 1, "roleCode": "SUPER_ADMIN", "roleName": "超级管理员",
    "description": "拥有系统全部权限", "status": "ACTIVE",
    "createdAt": "2026-08-25T08:00:00.000+00:00",
    "updatedAt": "2026-08-25T08:00:00.000+00:00",
}
PERMISSION = {
    "id": 5, "parentId": 3, "permissionCode": "system:user:list",
    "permissionName": "用户查询", "permissionType": "API",
    "apiPath": "GET /api/sysUser", "sortNum": 1,
    "description": "查询用户分页列表", "status": "ACTIVE",
    "createdAt": "2026-08-25T08:00:00.000+00:00",
    "updatedAt": "2026-08-25T08:00:00.000+00:00",
}

PARENT_PERMISSION = {
    "id": 3, "parentId": 0, "permissionCode": "system:user",
    "permissionName": "用户管理", "permissionType": "MENU",
    "apiPath": None, "sortNum": 10, "description": "用户管理菜单",
    "status": "ACTIVE", "createdAt": "2026-08-25T08:00:00.000+00:00",
    "updatedAt": "2026-08-25T08:00:00.000+00:00",
}

def api_response(data=None):
    """生成与后端 ApiResponse 一致的模拟响应。"""
    return json.dumps({"code": 200, "message": "操作成功", "data": data}, ensure_ascii=False)


def verify_signature(request):
    """确认角色、权限请求仍然经过前端统一签名拦截器。"""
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
    """按 RESTful 路径分别返回角色或权限分页、详情数据。"""
    request = route.request
    verify_signature(request)
    path = urlsplit(request.url).path
    if request.method == "GET" and path.endswith("/api/roles"):
        data = {"pageNum": 1, "pageSize": 10, "total": 1, "list": [ROLE]}
    elif request.method == "GET" and path.endswith("/api/permissions"):
        data = {"pageNum": 1, "pageSize": 10, "total": 2, "list": [PARENT_PERMISSION, PERMISSION]}
    elif request.method == "GET" and path.endswith("/api/roles/1"):
        data = ROLE
    elif request.method == "GET" and path.endswith("/api/permissions/5"):
        data = PERMISSION
    elif request.method == "POST":
        data = 2
    else:
        data = None
    route.fulfill(status=200, content_type="application/json", body=api_response(data))


with sync_playwright() as playwright:
    browser = playwright.chromium.launch(
        headless=True,
        executable_path=r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    )
    context = browser.new_context(viewport={"width": 1440, "height": 960})
    context.add_init_script("""
        localStorage.setItem('yq_token', 'mock-token');
        localStorage.setItem('yq_sign_secret', 'mock-sign-secret');
    """)
    page = context.new_page()
    console_errors = []
    page.on("console", lambda message: console_errors.append(message.text) if message.type == "error" else None)
    page.route("**/yq-admin/api/**", route_api)

    # 验证角色分页展示和新增抽屉。
    page.goto("http://127.0.0.1:5173/system/roles")
    page.wait_for_load_state("networkidle")
    assert page.get_by_text("角色矩阵", exact=True).is_visible()
    assert page.get_by_text("超级管理员", exact=True).is_visible()
    page.screenshot(path="tests/artifacts/roles-roomy.png", full_page=True)
    page.get_by_role("button", name="新增角色").click()
    assert page.get_by_text("新增系统角色", exact=True).is_visible()
    page.get_by_role("button", name="取消").last.click()

    # 验证权限分页展示和新增抽屉。
    page.goto("http://127.0.0.1:5173/system/permissions")
    page.wait_for_load_state("networkidle")
    assert page.get_by_text("权限图谱", exact=True).is_visible()
    assert page.get_by_text("system:user:list", exact=True).is_visible()
    assert page.get_by_title("父权限 ID 3").is_visible()
    page.screenshot(path="tests/artifacts/permissions-roomy.png", full_page=True)
    page.get_by_role("button", name="新增权限").click()
    assert page.get_by_text("新增系统权限", exact=True).is_visible()
    page.get_by_role("button", name="取消").last.click()

    browser.close()

if console_errors:
    raise AssertionError("浏览器控制台错误：" + " | ".join(console_errors))

print("System UI smoke test passed: role and permission pages, signed requests and drawers.")
