package com.cnhsk.learning.content.entity;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record LexemeExtra(
        List<Example> examples,
        List<String> tags,
        String structure,
        String explanation,
        String commonMistake,
        List<Exercise> exercises,
        /* Word picture uploaded by a content editor; imports must carry it over. */
        @JsonProperty("image_url") String imageUrl) {

    public LexemeExtra {
        examples = examples == null ? null : List.copyOf(examples);
        tags = tags == null ? null : List.copyOf(tags);
        exercises = exercises == null ? null : List.copyOf(exercises);
    }

    /** Content without a picture. */
    public LexemeExtra(List<Example> examples, List<String> tags, String structure, String explanation,
            String commonMistake, List<Exercise> exercises) {
        this(examples, tags, structure, explanation, commonMistake, exercises, null);
    }

    public static LexemeExtra empty() {
        return new LexemeExtra(null, null, null, null, null, null);
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Example(String cn, String pinyin, String vi) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Exercise(int no, String stem, List<Option> options, String answerKey, String explanation) {
        public Exercise {
            options = options == null ? null : List.copyOf(options);
        }
    }

    public record Option(String key, String text) {
    }
}
