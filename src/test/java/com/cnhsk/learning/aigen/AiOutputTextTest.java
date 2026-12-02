package com.cnhsk.learning.aigen;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AiOutputTextTest {

    private static final String JSON = "{\"questions\":[{\"stem\":\"a {b} c\"}]}";

    @Test
    void bareJsonIsKeptAsItIs() {
        assertThat(AiOutputText.jsonObject("  " + JSON + "\n")).isEqualTo(JSON);
    }

    @Test
    void markdownFenceWithOrWithoutLanguageIsRemoved() {
        assertThat(AiOutputText.jsonObject("```json\n" + JSON + "\n```")).isEqualTo(JSON);
        assertThat(AiOutputText.jsonObject("```\n" + JSON + "\n```\n")).isEqualTo(JSON);
    }

    @Test
    void sentencesAroundTheObjectAreDropped() {
        assertThat(AiOutputText.jsonObject("Đây là các câu hỏi:\n" + JSON + "\nChúc học tốt!")).isEqualTo(JSON);
    }

    @Test
    void textWithoutAnObjectIsReturnedForTheValidatorToReject() {
        assertThat(AiOutputText.jsonObject("Xin lỗi, tôi không thể")).isEqualTo("Xin lỗi, tôi không thể");
        assertThat(AiOutputText.jsonObject(null)).isNull();
    }
}
