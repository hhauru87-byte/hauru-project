package com.lzh.models.interview;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MockInterviewSessionParametersTest {

    @Test
    void newSessionStartsWithVersionZeroAndStableInitialState() {
        LocalDateTime now = LocalDateTime.of(2026, 9, 27, 20, 0);
        MapSqlParameterSource parameters = MockInterviewService.newSessionParameters(7L, Map.of(
                "resume_object_key", "student/resume/7/test.docx",
                "resume_file_name", "test.docx",
                "resume_text", "Java developer"
        ), now);

        assertThat(parameters.getValue("version")).isEqualTo(0);
        assertThat(parameters.getValue("current_question_follow_up_count")).isEqualTo(0);
        assertThat(parameters.getValue("profile_status")).isEqualTo("PROFILE_PROCESSING");
        assertThat(parameters.getValue("status")).isEqualTo("PROFILE_READY");
        assertThat(parameters.getValue("created_at")).isEqualTo(now);
        assertThat(parameters.getValue("updated_at")).isEqualTo(now);
    }
}
