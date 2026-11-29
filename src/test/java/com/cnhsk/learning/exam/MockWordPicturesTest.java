package com.cnhsk.learning.exam;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import com.cnhsk.learning.exam.MockWordPictures.Word;
import com.cnhsk.learning.knowledge.entity.Question;
import com.cnhsk.learning.knowledge.entity.QuestionOption;
import com.cnhsk.learning.knowledge.entity.QuestionStatus;
import com.cnhsk.learning.knowledge.entity.QuestionType;
import com.cnhsk.learning.practice.ServedItem;
import org.junit.jupiter.api.Test;

class MockWordPicturesTest {
    private static final Word MILK = new Word("WORD", "牛奶");
    private static final Word CUP = new Word("WORD", "杯子");
    private static final Word CHAIR = new Word("WORD", "椅子");
    private static final Word TV = new Word("WORD", "电视");

    @Test
    void optionsChangeOnlyWhenEveryOneHasItsOwnPhoto() {
        Question question = choose("MCK1-L3-001", "🥛", "🪑", "📺");

        assertThat(serve(question, Map.of(MILK, "milk", CHAIR, "chair")).options())
                .extracting(ServedItem.Option::imageUrl).containsOnlyNulls();
        assertThat(serve(question, Map.of(MILK, "same", CHAIR, "same", TV, "tv")).options())
                .extracting(ServedItem.Option::imageUrl).containsOnlyNulls();

        ServedItem served = serve(question, Map.of(MILK, "milk", CHAIR, "chair", TV, "tv"));
        assertThat(served.options()).extracting(ServedItem.Option::imageUrl).containsExactly("milk", "chair", "tv");
        // The result page still names the chosen picture by its emoji.
        assertThat(served.options()).extracting(ServedItem.Option::text).containsExactly("🥛", "🪑", "📺");
        assertThat(served.answer()).isEqualTo("A");
    }

    @Test
    void anEmojiStandsForAnotherWordInTheQuestionThatSaysSo() {
        Map<Word, String> photos = Map.of(MILK, "milk", CUP, "cup", CHAIR, "chair", TV, "tv");

        assertThat(serve(choose("MCK1-L2-011", "🥛", "🪑", "📺"), photos).options())
                .extracting(ServedItem.Option::imageUrl).containsExactly("cup", "chair", "tv");
        // Without a photo of the cup the question keeps its emoji instead of showing milk.
        assertThat(serve(choose("MCK1-L2-011", "🥛", "🪑", "📺"),
                Map.of(MILK, "milk", CHAIR, "chair", TV, "tv")).options())
                .extracting(ServedItem.Option::imageUrl).containsOnlyNulls();
    }

    @Test
    void emojiOpeningAStemBecomesThePhotoWhileTheSpeechStaysTheSame() {
        Question question = question("MCK1-L1-011", QuestionType.TRUE_FALSE, "🧑‍⚕️ 医生",
                List.of(option("A", "Đúng", true), option("B", "Sai", false)));
        question.setSkill("LISTENING");

        ServedItem served = serve(question, Map.of(new Word("WORD", "医生"), "doctor"));

        assertThat(served.prompt().imageUrl()).isEqualTo("doctor");
        assertThat(served.prompt().speakText()).isEqualTo("医生");
        assertThat(served.options()).extracting(ServedItem.Option::imageUrl).containsOnlyNulls();
    }

    @Test
    void variationSelectorsDoNotMatterAndOwnPicturesWin() {
        Question sun = question("MCK1-R1-006", QuestionType.TRUE_FALSE, "☀ 下雨",
                List.of(option("A", "Đúng", false), option("B", "Sai", true)));
        assertThat(serve(sun, Map.of(new Word("WORD", "太阳"), "sun")).prompt().imageUrl()).isEqualTo("sun");

        sun.setImageUrl("https://example.test/own.png");
        assertThat(serve(sun, Map.of(new Word("WORD", "太阳"), "sun")).prompt().imageUrl())
                .isEqualTo("https://example.test/own.png");
    }

    @Test
    void questionsOutsideMockPapersAndUnknownEmojiStayAsTheyAre() {
        Map<Word, String> photos = Map.of(MILK, "milk", CHAIR, "chair", TV, "tv");
        assertThat(serve(choose("PLC1-001", "🥛", "🪑", "📺"), photos).options())
                .extracting(ServedItem.Option::imageUrl).containsOnlyNulls();
        assertThat(serve(choose("MCK3-L1-002", "🥛", "🪑", "📦"), photos).options())
                .extracting(ServedItem.Option::imageUrl).containsOnlyNulls();
    }

    @Test
    void thingsOutsideTheWordListsUseTheirOwnPhotos() {
        Map<Word, String> photos = Map.of(new Word("WORD", "书包"), "bag", new Word("CHAR", "伞"), "umbrella",
                new Word("EXTRA", "帽子"), "hat");
        assertThat(serve(choose("MCK3-L1-005", "🎒", "☂️", "🧢"), photos).options())
                .extracting(ServedItem.Option::imageUrl).containsExactly("bag", "umbrella", "hat");
        assertThat(MockWordPictures.EXTRAS).allMatch(extra -> extra.id() < 0
                && MockWordPictures.neededBy(3).contains(new Word("EXTRA", extra.text())));
        assertThat(MockWordPictures.neededBy(1)).noneMatch(word -> word.kind().equals("EXTRA"));
    }

    @Test
    void neededWordsIncludeCharactersAndWordsOfOtherLevels() {
        assertThat(MockWordPictures.neededBy(1)).contains(new Word("CHAR", "猫"), new Word("WORD", "西瓜"), CUP);
        assertThat(MockWordPictures.neededBy(3)).contains(new Word("WORD", "空调")).doesNotContain(CUP);
        assertThat(MockWordPictures.characters()).contains("猫", "茶").doesNotContain("杯子");
    }

    private static ServedItem serve(Question question, Map<Word, String> photos) {
        return MockWordPictures.apply(question,
                QuestionItemFactory.fullFormat().create(question, 1).orElseThrow(), photos);
    }

    private static Question choose(String code, String a, String b, String c) {
        return question(code, QuestionType.IMAGE_MATCH, "桌子上有一个杯子。",
                List.of(option("A", a, true), option("B", b, false), option("C", c, false)));
    }

    private static Question question(String code, QuestionType type, String stem, List<QuestionOption> options) {
        Question question = new Question(code, type, (short) 1, stem);
        question.setOptions(options);
        question.setExplanation("Giải thích");
        question.setStatus(QuestionStatus.APPROVED);
        return question;
    }

    private static QuestionOption option(String key, String text, boolean correct) {
        return new QuestionOption(key, text, correct, null, null, null);
    }
}