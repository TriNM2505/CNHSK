package com.cnhsk.learning.exam;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.cnhsk.shared.media.MediaProperties;
import com.cnhsk.shared.security.JwtService;
import com.cnhsk.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class MockWordPicturesIntegrationTest extends AbstractIntegrationTest {
    private static final String WORD_IMAGES = "/api/admin/mock-prep/word-images";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private JwtService jwt;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private MediaProperties media;

    @BeforeEach
    void mediaAccount() {
        media.setCloudName("demo");
        media.setApiKey("key");
        media.setApiSecret("secret");
    }

    @AfterEach
    void cleanUp() {
        media.setCloudName("");
        media.setApiKey("");
        media.setApiSecret("");
        jdbc.update("DELETE FROM shared.app_settings WHERE key LIKE 'mock-exam.picture.%'");
        jdbc.update("UPDATE learning.lexemes SET extra = extra - 'image_url' WHERE kind = 'CHAR' AND text IN ('猫', '狗', '鸟', '您')");
    }

    @Test
    void uploadedPicturesReachTheNextAttemptButNotTheRunningOne() throws Exception {
        long editor = createUser();
        long cat = character("猫", 1);
        long dog = character("狗", 1);
        long bird = character("鸟", 2);
        long exam = examWithCatDogBird();

        upload(editor, cat, "cat", 200);
        upload(editor, dog, "dog", 200);
        long first = createUser();
        JsonNode running = start(first, exam, 201);
        assertThat(running.path("items").get(0).path("options").findValues("imageUrl")).isEmpty();

        upload(editor, bird, "bird", 200);
        assertThat(start(first, exam, 200).path("items").get(0).path("options").findValues("imageUrl")).isEmpty();
        JsonNode options = start(createUser(), exam, 201).path("items").get(0).path("options");
        assertThat(options.findValuesAsText("imageUrl")).containsExactly(url("cat"), url("dog"), url("bird"));

        JsonNode stored = mapper.readTree(jdbc.queryForObject("""
                SELECT q.options::text FROM learning.questions q
                JOIN learning.exam_questions eq ON eq.question_id = q.id WHERE eq.exam_id = ?
                """, String.class, exam));
        assertThat(stored.get(0).path("text").asText()).isEqualTo("🐱");
        assertThat(stored.findValues("image_url")).allMatch(JsonNode::isNull);
    }

    @Test
    void uploadListShowsNeededCharactersFirstAndOtherCharactersAreRefused() throws Exception {
        long editor = createUser();
        character("猫", 1);
        long other = character("您", 1);

        JsonNode words = json(mvc.perform(get(WORD_IMAGES).param("level", "1").header("Authorization", bearer(editor)))
                .andExpect(status().isOk()).andReturn());
        assertThat(words.get(0).path("usedInExam").asBoolean()).isTrue();
        assertThat(words.findValuesAsText("text")).contains("猫").doesNotContain("您");

        upload(editor, other, "you", 404);
    }

    @Test
    void extraThingsAreUploadedListedAndRemovedWithoutBecomingWords() throws Exception {
        long editor = createUser();
        assertThat(list(editor, 1).findValuesAsText("text")).doesNotContain("帽子");
        upload(editor, -2, "hat", 200);
        JsonNode hat = null;
        for (JsonNode word : list(editor, 3)) if (word.path("lexemeId").asLong() == -2) hat = word;
        assertThat(hat).isNotNull();
        assertThat(hat.path("imageUrl").asText()).isEqualTo(url("hat"));
        assertThat(hat.path("usedInExam").asBoolean()).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM learning.lexemes WHERE text = '帽子'", Integer.class)).isZero();

        mvc.perform(delete(WORD_IMAGES + "/{id}", -2).header("Authorization", bearer(editor)))
                .andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM shared.app_settings WHERE key = 'mock-exam.picture.2'",
                Integer.class)).isZero();
        upload(editor, -99, "none", 404);
    }

    private JsonNode list(long editor, int level) throws Exception {
        return json(mvc.perform(get(WORD_IMAGES).param("level", Integer.toString(level))
                .header("Authorization", bearer(editor))).andExpect(status().isOk()).andReturn());
    }

    private long examWithCatDogBird() {
        long exam = jdbc.queryForObject("""
                INSERT INTO learning.exams (code, title, hsk_level, status, sections)
                VALUES (?, 'Đề tự soạn', 1, 'PUBLISHED', '[{"index":0,"name":"Đọc"}]'::jsonb) RETURNING id
                """, Long.class, "TEST-" + UUID.randomUUID());
        long question = jdbc.queryForObject("""
                INSERT INTO learning.questions (code, qtype, hsk_level, stem, options, explanation, status)
                VALUES (?, 'IMAGE_MATCH', 1, '我的猫很漂亮。',
                        '[{"key":"A","text":"🐱","is_correct":true},{"key":"B","text":"🐶","is_correct":false},
                          {"key":"C","text":"🐦","is_correct":false}]'::jsonb, 'Giải thích tự soạn', 'APPROVED')
                RETURNING id
                """, Long.class, "MCK1-T-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        jdbc.update("INSERT INTO learning.exam_questions (exam_id, question_id, section_index, order_index, points) "
                + "VALUES (?, ?, 0, 1, 1)", exam, question);
        return exam;
    }

    private long character(String text, int level) {
        return jdbc.queryForObject("""
                INSERT INTO learning.lexemes (kind, text, pinyin, meaning_vi, hsk_level) VALUES ('CHAR', ?, 'x', 'x', ?)
                ON CONFLICT (kind, text) DO UPDATE SET hsk_level = EXCLUDED.hsk_level RETURNING id
                """, Long.class, text, level);
    }

    private void upload(long editor, long lexeme, String name, int expected) throws Exception {
        mvc.perform(put(WORD_IMAGES + "/{id}", lexeme).header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("imageUrl", url(name),
                                "publicId", media.getWordImageFolder() + "/" + name))))
                .andExpect(status().is(expected));
    }

    private static String url(String name) {
        return "https://res.cloudinary.com/demo/image/upload/" + name + ".jpg";
    }

    private JsonNode start(long user, long exam, int expected) throws Exception {
        return json(mvc.perform(post("/api/exams/{id}/attempts", exam).header("Authorization",
                        "Bearer " + jwt.issueAccessToken(user, List.of("LEARNER"), false, UUID.randomUUID())))
                .andExpect(status().is(expected)).andReturn());
    }

    private long createUser() throws Exception {
        String password = "Aa1" + UUID.randomUUID();
        return json(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("email", UUID.randomUUID() + "@example.test",
                                "password", password, "confirmPassword", password, "displayName", "Picture test user",
                                "acceptTerms", true))))
                .andExpect(status().isCreated()).andReturn()).path("userId").asLong();
    }

    private JsonNode json(MvcResult result) throws Exception {
        return mapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private String bearer(long user) {
        return "Bearer " + jwt.issueAccessToken(user, List.of("CONTENT_EDITOR"), false, UUID.randomUUID());
    }
}