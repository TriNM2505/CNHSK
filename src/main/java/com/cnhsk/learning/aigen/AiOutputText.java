package com.cnhsk.learning.aigen;

/**
 * The model is asked for a bare JSON object but sometimes wraps it in a ```json fence or adds a sentence
 * before or after it. This keeps only the object so one stray line does not fail a whole batch; anything
 * that is still not valid JSON is rejected by the validator as before.
 */
final class AiOutputText {

    private AiOutputText() { }

    static String jsonObject(String text) {
        if (text == null) return null;
        String body = text.strip();
        if (body.startsWith("```")) {
            int firstLine = body.indexOf('\n');
            body = firstLine < 0 ? "" : body.substring(firstLine + 1);
            if (body.endsWith("```")) body = body.substring(0, body.length() - 3);
            body = body.strip();
        }
        int start = body.indexOf('{');
        int end = body.lastIndexOf('}');
        return start >= 0 && end > start ? body.substring(start, end + 1) : body;
    }
}
