from pathlib import Path

from playwright.sync_api import Route, sync_playwright


TEST_STATE = {"stream_sent": False}


def fulfill_api(route: Route) -> None:
    """
    使用固定数据模拟 AI 会话接口和 SSE 回答。

    参数:
        route: Playwright 拦截到的浏览器请求。
    返回:
        无返回值；方法直接向浏览器返回模拟响应。
    """
    request = route.request
    url = request.url
    if url.endswith("/student/ai-chat/sessions") and request.method == "GET":
        route.fulfill(
            content_type="application/json",
            body='{"code":200,"message":"操作成功","data":['
                 '{"id":101,"title":"Spring Boot 学习","status":"ACTIVE",'
                 '"createdAt":"2026-09-02T10:00:00","updatedAt":"2026-09-02T18:30:00"},'
                 '{"id":100,"title":"Java 接口是什么","status":"ACTIVE",'
                 '"createdAt":"2026-09-01T09:00:00","updatedAt":"2026-09-01T09:20:00"}]}',
        )
        return
    if url.endswith("/student/ai-chat/sessions/101/messages/stream"):
        TEST_STATE["stream_sent"] = True
        route.fulfill(
            status=200,
            headers={"Content-Type": "text/event-stream; charset=utf-8"},
            body=(
                'event: message_start\ndata: {"model":"qwen-plus"}\n\n'
                'event: chunk\ndata: {"content":"Spring Boot 可以快速"}\n\n'
                'event: chunk\ndata: {"content":"搭建 Java 后端项目。"}\n\n'
                'event: done\ndata: {"message":"完成","model":"qwen-plus"}\n\n'
            ),
        )
        return
    if url.endswith("/student/ai-chat/sessions/101/runs"):
        route.fulfill(
            content_type="application/json",
            body='{"code":200,"message":"操作成功","data":['
                 '{"id":9,"requestId":"stopped-1","traceId":"trace-1","sessionId":101,'
                 '"userMessageId":5,"status":"STOPPED","partialContent":"已经生成的部分",'
                 '"startedAt":"2026-09-02T18:30:30","finishedAt":"2026-09-02T18:30:31"},'
                 '{"id":10,"requestId":"failed-1","traceId":"trace-2","sessionId":101,'
                 '"userMessageId":6,"status":"FAILED","errorMessage":"网络连接异常，请稍后重试",'
                 '"startedAt":"2026-09-02T18:32:00","finishedAt":"2026-09-02T18:32:01"},'
                 '{"id":11,"requestId":"processing-1","traceId":"trace-3","sessionId":101,'
                 '"userMessageId":7,"status":"PROCESSING",'
                 '"startedAt":"2026-09-02T18:33:00"}]}',
        )
        return
    if url.endswith("/student/ai-chat/sessions/101/messages"):
        extra_messages = (
            ',{"id":3,"sessionId":101,"role":"user","content":"请解释 Spring Boot",'
            '"createdAt":"2026-09-02T18:31:00"},'
            '{"id":4,"sessionId":101,"role":"assistant",'
            '"content":"Spring Boot 可以快速搭建 Java 后端项目。","model":"qwen-plus",'
            '"createdAt":"2026-09-02T18:31:01"}'
            if TEST_STATE["stream_sent"] else ""
        )
        route.fulfill(
            content_type="application/json",
            body='{"code":200,"message":"操作成功","data":['
                 '{"id":1,"sessionId":101,"role":"user","content":"什么是 Spring Boot？",'
                 '"createdAt":"2026-09-02T18:29:00"},'
                 '{"id":2,"sessionId":101,"role":"assistant",'
                 '"content":"它是用于快速开发 Java 后端项目的框架。","model":"qwen-plus",'
                 '"createdAt":"2026-09-02T18:30:00"},'
                 '{"id":5,"sessionId":101,"role":"user","content":"停止测试",'
                 '"createdAt":"2026-09-02T18:30:30"},'
                 '{"id":6,"sessionId":101,"role":"user","content":"失败测试",'
                 '"createdAt":"2026-09-02T18:32:00"},'
                 '{"id":7,"sessionId":101,"role":"user","content":"恢复生成测试",'
                 '"createdAt":"2026-09-02T18:33:00"}' + extra_messages + ']}',
        )
        return
    route.fulfill(status=404, content_type="application/json", body='{"message":"未模拟的接口"}')


def main() -> None:
    """
    打开 AI 问答页面、发送问题并保存页面截图。

    参数:
        无。
    返回:
        无返回值；断言失败时进程退出码不为零。
    """
    screenshot = Path("target/ai-chat-page.png").resolve()
    screenshot.parent.mkdir(parents=True, exist_ok=True)
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(
            headless=True,
            executable_path=r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        )
        page = browser.new_page(viewport={"width": 1440, "height": 960})
        console_errors: list[str] = []
        page.on(
            "console",
            lambda event: console_errors.append(event.text)
            if event.type == "error" else None,
        )
        page.add_init_script(
            """localStorage.setItem('yanque_student_token', 'test-token');
            localStorage.setItem('yanque_student_sign_secret', 'test-sign-secret');"""
        )
        page.route("**/yq-admin/student/ai-chat/**", fulfill_api)
        page.goto("http://127.0.0.1:5174/ai-chat")
        page.wait_for_load_state("networkidle")
        page.get_by_role("heading", name="Spring Boot 学习").wait_for()
        page.get_by_text("已经生成的部分", exact=False).wait_for()
        page.get_by_text("回答已停止", exact=False).wait_for()
        page.get_by_text("网络连接异常，请稍后重试", exact=False).wait_for()
        page.get_by_text("正在生成", exact=True).wait_for()
        page.get_by_placeholder("输入你的问题，Enter 发送，Shift + Enter 换行").fill(
            "请解释 Spring Boot"
        )
        page.locator(".ai-composer-actions .ant-btn-primary").click()
        page.locator(
            ".ai-message-content",
            has_text="Spring Boot 可以快速搭建 Java 后端项目。",
        ).wait_for()
        page.screenshot(path=str(screenshot), full_page=True)
        assert not console_errors, f"浏览器控制台存在错误: {console_errors}"
        browser.close()
    print(f"AI_CHAT_PAGE_OK screenshot={screenshot}")


if __name__ == "__main__":
    main()
