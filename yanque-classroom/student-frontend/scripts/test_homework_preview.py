from playwright.sync_api import Route, sync_playwright


def fulfill_api(route: Route) -> None:
    """模拟学生作业列表和后端同源文件预览接口。"""
    request = route.request
    if request.method == "GET" and "/student/homeworks?" in request.url:
        route.fulfill(
            content_type="application/json",
            body='{"code":200,"message":"操作成功","data":{"total":1,"pageNum":1,'
                 '"pageSize":10,"records":[{"id":10,"title":"作业测试",'
                 '"homeworkDate":"2026-06-15","classContent":"测试",'
                 '"deadline":"2026-06-15T23:59:59","contentFileName":"作业测试.md",'
                 '"contentObjectKey":"homework/content/1/test.md","answerVisible":false,'
                 '"submitted":false}]}}',
        )
        return
    if "/student/homeworks/10/preview" in request.url:
        route.fulfill(
            status=200,
            headers={"Content-Type": "text/markdown; charset=utf-8"},
            body="# 作业要求\n\n请完成在线预览测试。",
        )
        return
    route.fulfill(status=404, content_type="application/json", body='{"message":"未模拟的接口"}')


def main() -> None:
    """验证 Markdown 文件通过 Java 同源接口返回并显示在预览弹窗。"""
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(
            headless=True,
            executable_path=r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        )
        page = browser.new_page(viewport={"width": 1280, "height": 800})
        errors: list[str] = []
        page.on("console", lambda event: errors.append(event.text) if event.type == "error" else None)
        page.add_init_script(
            """localStorage.setItem('yanque_student_token', 'test-token');
            localStorage.setItem('yanque_student_sign_secret', 'test-sign-secret');
            localStorage.setItem('yanque_student_info', '{"id":1,"name":"测试学生"}');"""
        )
        page.route("**/yq-admin/student/homeworks**", fulfill_api)
        page.goto("http://127.0.0.1:5174/homeworks")
        page.wait_for_load_state("networkidle")
        page.locator(".homework-action-item .ant-btn-primary").first.click()
        heading = page.locator(".student-markdown-preview h1")
        heading.wait_for()
        assert heading.text_content() == "作业要求"
        assert not errors, f"浏览器控制台存在错误: {errors}"
        browser.close()
    print("HOMEWORK_PREVIEW_OK")


if __name__ == "__main__":
    main()
