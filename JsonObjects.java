package com.demo.ejb.faceframe;

import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;

import java.io.StringReader;

/**
 * Reads the settings JSON with JSON-P. The values keep their JSON types (text, number, true/false), so the editor
 * gets them as they are in the table.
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
    static JsonObject parse(String json, String fileName) throws StencilException {
        requireShallowSingleObject(json, fileName);
        try (JsonReader reader = Json.createReader(new StringReader(json))) {
            return reader.readObject();
        } catch (RuntimeException e) {
            // JsonParsingException on broken JSON, JsonException when it is not an object, UnsupportedOperationException
            // from Parsson for a number of more than 1100 characters
            throw new StencilException(fileName + ": not a valid JSON object ("
                    + StencilException.printable(String.valueOf(e.getMessage())) + ")", e);
        }
    }

    /**
     * Before the parser sees the JSON: counts brackets outside of strings, and requires that nothing but white
     * space follows the first value (JsonReader.readObject() would ignore text after the end).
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
