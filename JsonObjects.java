package com.demo.ejb.faceframe;

import jakarta.json.bind.Jsonb;

import java.util.Map;

/**
 * Reads the settings JSON into plain maps and lists with JSON-B. That keeps the JSON types (text, number,
 * true/false), so the editor gets the values as they are in the table.
 */
final class JsonObjects {

    /** More than the settings need; keeps very deep JSON away from the parser, which could overflow the stack. */
    private static final int MAX_NESTING = 8;

    private JsonObjects() {
    }

    /**
     * @param fileName the name served to the browser, for the messages
     * @return the top-level object
     */
    static Map<?, ?> parse(Jsonb jsonb, String json, String fileName) throws StencilException {
        requireShallowSingleObject(json, fileName);
        Object root = jsonb.fromJson(json, Object.class);
        if (!(root instanceof Map<?, ?> object)) {
            throw new StencilException(fileName + ": not a valid JSON object");
        }
        return object;
    }

    /**
     * Before the parser sees the JSON: counts brackets outside of strings, and requires that nothing but white
     * space follows the first value (JSON-B would ignore text after the end).
     */
    private static void requireShallowSingleObject(String json, String fileName) throws StencilException {
        int depth = 0;
        boolean inString = false;
        boolean ended = false;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (inString) {
                if (c == '\\') {
                    i++; // skip the escaped character
                } else if (c == '"') {
                    inString = false;
                }
            } else if (ended && !isWhitespace(c)) {
                throw new StencilException(fileName + ": not a valid JSON object (text after the end)");
            } else if (c == '"') {
                inString = true;
            } else if (c == '{' || c == '[') {
                if (++depth > MAX_NESTING) {
                    throw new StencilException(fileName + ": nested more than " + MAX_NESTING + " levels");
                }
            } else if (c == '}' || c == ']') {
                ended = --depth == 0;
            }
        }
    }

    private static boolean isWhitespace(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r';
    }
}
