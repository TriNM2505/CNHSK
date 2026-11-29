package com.cnhsk.learning.exam;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.cnhsk.learning.knowledge.EmojiText;
import com.cnhsk.learning.knowledge.entity.Question;
import com.cnhsk.learning.knowledge.entity.QuestionType;
import com.cnhsk.learning.practice.ServedItem;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Replaces the emoji pictures of mock-exam questions with the photos editors uploaded for the words they stand for.
 * Photos go into the attempt being started; stored questions and running attempts are never changed.
 */
@Component
public class MockWordPictures {
    private static final String MOCK_CODE = "MCK";
    /**
     * One line per picture: emoji, kind and text of its word, HSK levels of the mock papers using that word. A line
     * starting with a question code applies to that question only, where the emoji stands for another word.
     * EXTRA marks a thing outside the HSK lists. Emoji left out keep their questions unchanged.
     */
    private static final String PICTURES = """
            🍎 WORD 苹果 123
            📺 WORD 电视 123
            ✈ WORD 飞机 123
            🍚 WORD 米饭 12
            😴 WORD 睡觉 12
            💻 WORD 电脑 13
            🏥 WORD 医院 123
            🍵 CHAR 茶 12
            🏫 WORD 学校 123
            🚕 WORD 出租车 123
            🌧 WORD 下雨 123
            📞 WORD 打电话 1
            🏪 WORD 商店 12
            🐱 CHAR 猫 123
            🥛 WORD 牛奶 12
            ☀ WORD 太阳 123
            🚆 WORD 火车 123
            🪑 WORD 椅子 1
            🐶 CHAR 狗 123
            🥶 CHAR 冷 1
            🧑‍⚕ WORD 医生 12
            👕 WORD 衣服 123
            🐦 CHAR 鸟 13
            🧑‍🏫 WORD 老师 12
            💰 CHAR 钱 1
            🚗 WORD 开车 1
            🥚 WORD 鸡蛋 12
            ❄ CHAR 雪 12
            🧑‍🎓 WORD 学生 12
            💧 CHAR 水 1
            🍉 WORD 西瓜 123
            🍌 WORD 香蕉 123
            🥵 CHAR 热 1
            🎬 WORD 电影 1
            📱 WORD 手机 123
            ✍ CHAR 写 1
            🧑‍🍳 WORD 做饭 12
            📖 CHAR 书 123
            ⚽ WORD 足球 2
            🏊 WORD 游泳 23
            🏀 WORD 篮球 2
            🐟 CHAR 鱼 2
            ☕ WORD 咖啡 23
            🏃 WORD 跑步 2
            💃 WORD 跳舞 2
            🎂 WORD 生日 2
            🚌 WORD 公交车 23
            🚲 WORD 自行车 23
            ⌚ WORD 手表 23
            🍜 WORD 面条儿 23
            💊 CHAR 药 23
            👀 WORD 眼睛 2
            😄 CHAR 笑 23
            😢 CHAR 哭 23
            🚪 CHAR 门 2
            📰 WORD 报纸 2
            🐑 CHAR 羊 2
            🎤 CHAR 唱 23
            🧺 WORD 洗衣机 2
            🚶 WORD 走路 2
            ⚫ WORD 黑色 2
            ⚪ WORD 白色 2
            🔴 WORD 红色 2
            🎁 WORD 礼物 2
            ⛰ CHAR 山 3
            🎒 WORD 书包 3
            🧳 WORD 行李 3
            🐼 WORD 大熊猫 3
            ☂ CHAR 伞 3
            🛁 WORD 洗澡 3
            🍞 WORD 面包 3
            🛂 WORD 护照 3
            🐴 CHAR 马 3
            🌟 CHAR 星 3
            🌙 WORD 月亮 3
            🥢 WORD 筷子 3
            🥄 WORD 勺子 3
            📓 WORD 本子 3
            👖 WORD 裤子 3
            👗 WORD 裙子 3
            🎧 WORD 耳机 3
            🚇 WORD 地铁 3
            📷 WORD 相机 3
            🍺 WORD 啤酒 3
            🌸 CHAR 花 3
            📕 WORD 词典 3
            🍽 WORD 盘子 3
            🪥 WORD 牙刷 3
            🚢 CHAR 船 3
            🔥 CHAR 火 3
            👟 CHAR 鞋 3
            😡 WORD 生气 3
            MCK1-L2-011#🥛 WORD 杯子 1
            MCK2-L1-013#✈ WORD 机场 2
            MCK3-L1-008#🎂 WORD 蛋糕 3
            MCK3-L1-026#❄ WORD 空调 3
            MCK3-L1-030#🏫 WORD 黑板 3
            🍳 WORD 做饭 12
            📦 EXTRA 纸箱 3
            🧢 EXTRA 帽子 3
            🍪 EXTRA 饼干 3
            🔑 EXTRA 钥匙 3
            🍴 EXTRA 叉子 3
            🧃 EXTRA 果汁 3
            🍓 EXTRA 草莓 3
            🍇 EXTRA 葡萄 3
            🍊 EXTRA 橙子 3
            """;
    private static final String EXTRA = "EXTRA";
    private static final String EXTRA_SETTING = "mock-exam.picture.";
    /**
     * Things drawn in the papers that are no word of the HSK lists. Their photos are kept as settings, so they never
     * become vocabulary; negative ids tell them apart from lexemes in the upload list.
     */
    public static final List<Extra> EXTRAS = List.of(new Extra(-1, "纸箱", "zhǐxiāng", "thùng các-tông"),
            new Extra(-2, "帽子", "màozi", "cái mũ"), new Extra(-3, "饼干", "bǐnggān", "bánh quy"),
            new Extra(-4, "钥匙", "yàoshi", "chìa khoá"), new Extra(-5, "叉子", "chāzi", "cái nĩa"),
            new Extra(-6, "果汁", "guǒzhī", "nước hoa quả"), new Extra(-7, "草莓", "cǎoméi", "dâu tây"),
            new Extra(-8, "葡萄", "pútao", "nho"), new Extra(-9, "橙子", "chéngzi", "quả cam"));

    public record Extra(long id, String text, String pinyin, String meaningVi) {
        public String setting() {
            return EXTRA_SETTING + -id;
        }
    }

    /** A word or single character (the natural key of a lexeme), or an extra thing. */
    public record Word(String kind, String text) {}

    private static final Map<String, Word> WORDS = new HashMap<>();
    private static final Map<Word, String> LEVELS = new HashMap<>();

    static {
        PICTURES.lines().filter(line -> !line.isBlank()).forEach(line -> {
            String[] part = line.strip().split(" ");
            Word word = new Word(part[1], part[2]);
            if (WORDS.put(part[0], word) != null) throw new IllegalStateException("Duplicate picture " + part[0]);
            LEVELS.put(word, part[3]);
        });
    }

    private final NamedParameterJdbcTemplate jdbc;

    public MockWordPictures(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Words, characters and extra things whose photo the mock papers of one level use; some belong to another HSK level. */
    public static Set<Word> neededBy(int level) {
        return LEVELS.entrySet().stream().filter(entry -> entry.getValue().contains(Integer.toString(level)))
                .map(Map.Entry::getKey).collect(Collectors.toUnmodifiableSet());
    }

    public static boolean isNeeded(Word word) {
        return LEVELS.containsKey(word);
    }

    /** Single characters the mock papers need a photo for. */
    public static Set<String> characters() {
        return LEVELS.keySet().stream().filter(word -> word.kind().equals("CHAR")).map(Word::text)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Photos by word; nothing is read when none of the questions belongs to a mock paper. */
    Map<Word, String> photos(Collection<Question> questions) {
        if (questions.stream().noneMatch(MockWordPictures::isMock)) return Map.of();
        Map<Word, String> photos = new HashMap<>();
        jdbc.query("""
                SELECT kind, text, extra->>'image_url' AS image_url FROM learning.lexemes
                WHERE text IN (:texts) AND kind IN ('WORD', 'CHAR') AND coalesce(btrim(extra->>'image_url'), '') <> ''
                """, Map.of("texts", LEVELS.keySet().stream().map(Word::text).toList()),
                row -> {
                    photos.put(new Word(row.getString("kind"), row.getString("text")), row.getString("image_url"));
                });
        Map<String, String> extraBySetting = EXTRAS.stream().collect(Collectors.toMap(Extra::setting, Extra::text));
        jdbc.query("SELECT key, value FROM shared.app_settings WHERE key IN (:keys)",
                Map.of("keys", extraBySetting.keySet()), row -> {
                    photos.put(new Word(EXTRA, extraBySetting.get(row.getString("key"))), row.getString("value"));
                });
        return photos;
    }

    /**
     * The item with photos in place of its emoji. Options change only when every one of them gets its own photo: a
     * photo among emoji would stand out. The emoji text stays, the result page shows it.
     */
    static ServedItem apply(Question question, ServedItem item, Map<Word, String> photos) {
        if (photos.isEmpty() || !isMock(question)) return item;
        ServedItem.Prompt prompt = withPhoto(question, item.prompt(), photos);
        List<ServedItem.Option> options = question.getQtype() == QuestionType.IMAGE_MATCH
                ? withPhotos(question, item.options(), photos) : item.options();
        return new ServedItem(item.no(), item.type(), item.skill(), item.lexemeId(), prompt, options, item.answer(),
                item.accept(), item.explanation(), item.rules(), item.questionId(), item.targetKid());
    }

    private static ServedItem.Prompt withPhoto(Question question, ServedItem.Prompt prompt, Map<Word, String> photos) {
        if (prompt.imageUrl() != null) return prompt;
        String stem = question.getStem().strip();
        String photo = photo(question, stem.substring(0, EmojiText.leadingPictureLength(stem)), photos);
        return photo == null ? prompt : new ServedItem.Prompt(prompt.text(), prompt.pinyin(), prompt.sinoViet(),
                prompt.meaning(), prompt.audioUrl(), prompt.sentence(), prompt.hint(), prompt.examples(), prompt.kind(),
                prompt.strokeCount(), prompt.speakText(), photo);
    }

    private static List<ServedItem.Option> withPhotos(Question question, List<ServedItem.Option> options,
            Map<Word, String> photos) {
        List<ServedItem.Option> result = options.stream().map(option -> option.imageUrl() != null ? option
                : new ServedItem.Option(option.key(), option.text(), photo(question, option.text(), photos))).toList();
        Set<String> distinct = new HashSet<>();
        return result.stream().allMatch(option -> option.imageUrl() != null && distinct.add(option.imageUrl()))
                ? result : options;
    }

    private static String photo(Question question, String emoji, Map<Word, String> photos) {
        // The same emoji may be typed with or without the variation selector.
        String icon = emoji.strip().replace("\uFE0F", "");
        Word word = WORDS.getOrDefault(question.getCode() + "#" + icon, WORDS.get(icon));
        return word == null ? null : photos.get(word);
    }

    private static boolean isMock(Question question) {
        return question.getCode() != null && question.getCode().startsWith(MOCK_CODE);
    }
}
