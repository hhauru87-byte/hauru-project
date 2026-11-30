package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.models.mcp.service.StudioSkillService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 公开 Skill 安装和下载接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/public")
public class PublicSkillController {

    @Autowired
    private StudioSkillService studioSkillService;

    /**
     * 下载 Skill ZIP 文件。
     *
     * @param skillCode Skill 编码
     * @param response HTTP 响应
     * @throws Exception 下载异常
     */
    @GetMapping("/skills/{skillCode}/download")
    public void downloadSkill(@PathVariable String skillCode, HttpServletResponse response) throws Exception {
        String markdown = studioSkillService.readSkillMarkdown(skillCode);
        String fileName = skillCode + ".zip";
        response.setContentType("application/zip");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encode(fileName));

        ZipOutputStream zipOutputStream = new ZipOutputStream(response.getOutputStream(), StandardCharsets.UTF_8);
        ZipEntry entry = new ZipEntry("SKILL.md");
        zipOutputStream.putNextEntry(entry);
        zipOutputStream.write(markdown.getBytes(StandardCharsets.UTF_8));
        zipOutputStream.closeEntry();
        zipOutputStream.finish();
    }

    /**
     * 下载教学版 bear-skill 安装脚本。
     *
     * @return 安装脚本文本
     */
    @GetMapping(value = "/bear-skill/install.sh", produces = "text/plain;charset=UTF-8")
    public String installScript() {
        return "#!/usr/bin/env bash\n"
                + "set -e\n"
                + "mkdir -p \"$HOME/.local/bin\"\n"
                + "cat > \"$HOME/.local/bin/bear-skill\" <<'EOF'\n"
                + "#!/usr/bin/env bash\n"
                + "set -e\n"
                + "if [ \"$1\" != \"install\" ]; then echo \"Usage: bear-skill install <skillCode> --base-url <url> [--codex]\"; exit 1; fi\n"
                + "SKILL_CODE=\"$2\"\n"
                + "BASE_URL=\"http://localhost:8091\"\n"
                + "TARGET_DIR=\"$PWD/.cursor/skills/$SKILL_CODE\"\n"
                + "for arg in \"$@\"; do if [ \"$prev\" = \"--base-url\" ]; then BASE_URL=\"$arg\"; fi; prev=\"$arg\"; done\n"
                + "if printf '%s\\n' \"$@\" | grep -q -- \"--codex\"; then TARGET_DIR=\"$HOME/.codex/skills/$SKILL_CODE\"; fi\n"
                + "mkdir -p \"$TARGET_DIR\"\n"
                + "TMP_ZIP=\"$(mktemp)\"\n"
                + "curl -fsSL \"$BASE_URL/api/public/skills/$SKILL_CODE/download\" -o \"$TMP_ZIP\"\n"
                + "unzip -q -o \"$TMP_ZIP\" -d \"$TARGET_DIR\"\n"
                + "rm -f \"$TMP_ZIP\"\n"
                + "echo \"Installed $SKILL_CODE to $TARGET_DIR\"\n"
                + "EOF\n"
                + "chmod +x \"$HOME/.local/bin/bear-skill\"\n"
                + "echo \"bear-skill installed to $HOME/.local/bin/bear-skill\"\n";
    }

    /**
     * URL 编码。
     *
     * @param value 原始值
     * @return 编码后的值
     */
    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
