package com.demo.ejb.faceframe;

import com.demo.ejb.faceframe.entity.FaceFrameStencil;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Checks the texts of the stencils and stickers and writes {@code stencils.json}, the list the editor loads:
 * <pre>
 * { "version": 1, "stencils": [
 *   { "id": "img-star-ring", "file": "img-star-ring.png", "label": "Star ring",
 *     "category": "Celebration", "tags": ["stars"] } ],
 *   "stickers": [
 *   { "id": "heart", "file": "stickers/heart.png", "label": "Heart" } ] }
 * </pre>
 */
final class StencilManifest {

    static final String FILE_NAME = "stencils.json";
    static final String CONTENT_TYPE = "application/json";

    private static final int VERSION = 1;
    /**
     * Same characters as the editor accepts; the {@code img-} prefix keeps them apart from the built-in stencils
     * (the editor ignores a stencil whose id is already taken).
     */
    private static final Pattern SAFE_ID = Pattern.compile("img-[A-Za-z0-9][\\w-]{0,59}");
    /** Stickers have their own list, so no prefix; same characters and length as the sticker ids in the editor. */
    private static final Pattern SAFE_STICKER_ID = Pattern.compile("[A-Za-z0-9][\\w-]{0,63}");
    /**
     * Control characters, line/paragraph separators, text direction controls, byte order mark and HTML brackets.
     * Other invisible characters stay allowed: zero width (non-)joiner and soft hyphen are needed for emoji
     * sequences and for some languages.
     */
    private static final Pattern UNSAFE_CHARS =
            Pattern.compile("[\\p{Cc}\\p{Zl}\\p{Zp}\\u061C\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF<>]");
    // the editor cuts longer texts (counted in UTF-16 units, like String.length()), so they are rejected here
    private static final int MAX_LABEL = 40;
    private static final int MAX_CATEGORY = 30;
    private static final int MAX_TAGS = 10;
    private static final int MAX_TAG = 30;

    private StencilManifest() {
    }

    /** @param file path of the image, as in the request of the browser */
    static Map<String, Object> stencil(FaceFrameStencil row, String file) throws StencilException {
        if (row.getId() == null || !SAFE_ID.matcher(row.getId()).matches()) {
            throw new StencilException(
                    "id must start with img- and contain only A-Z, a-z, 0-9, _ and - (max. 64 characters)");
        }
        Map<String, Object> stencil = entry(row, file);
        stencil.put("category", text(row.getCategory(), MAX_CATEGORY, "category"));
        List<String> tags = tags(row.getTags());
        if (!tags.isEmpty()) {
            stencil.put("tags", tags);
        }
        return stencil;
    }

    /** @param file path of the image, as in the request of the browser */
    static Map<String, Object> sticker(FaceFrameStencil row, String file) throws StencilException {
        if (row.getId() == null || !SAFE_STICKER_ID.matcher(row.getId()).matches()) {
            throw new StencilException("id must contain only A-Z, a-z, 0-9, _ and - (max. 64 characters)");
        }
        return entry(row, file);
    }

    static byte[] toJson(List<Map<String, Object>> stencils, List<Map<String, Object>> stickers)
            throws StencilException {
        // LinkedHashMap: the fields are written in this order
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("version", VERSION);
        result.put("stencils", stencils);
        if (!stickers.isEmpty()) {
            result.put("stickers", stickers);
        }
        try (Jsonb jsonb = JsonbBuilder.create()) {
            return jsonb.toJson(result).getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            // Jsonb.close() declares Exception
            throw new StencilException(FILE_NAME + ": cannot be written", e);
        }
    }

    private static Map<String, Object> entry(FaceFrameStencil row, String file) throws StencilException {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("id", row.getId());
        entry.put("file", file);
        entry.put("label", text(row.getLabel(), MAX_LABEL, "label"));
        return entry;
    }

    /** Comma separated; empty parts are skipped. */
    private static List<String> tags(String value) throws StencilException {
        List<String> tags = new ArrayList<>();
        if (value == null) {
            return tags;
        }
        for (String tag : value.split(",")) {
            if (!trimSpaces(tag).isEmpty()) {
                tags.add(text(tag, MAX_TAG, "tag"));
            }
        }
        if (tags.size() > MAX_TAGS) {
            throw new StencilException("more than " + MAX_TAGS + " tags");
        }
        return tags;
    }

    private static String text(String value, int maxLength, String where) throws StencilException {
        String trimmed = value == null ? "" : trimSpaces(value);
        if (trimmed.isEmpty()) {
            throw new StencilException(where + " is empty");
        }
        if (UNSAFE_CHARS.matcher(trimmed).find()) {
            throw new StencilException(where + " contains control characters, text direction marks or < >: "
                    + StencilException.printable(trimmed));
        }
        if (trimmed.length() > maxLength) {
            throw new StencilException(where + " is longer than " + maxLength + " characters: "
                    + StencilException.printable(trimmed));
        }
        return trimmed;
    }

    /**
     * Like JavaScript's trim(): also no-break and ideographic spaces, which String.strip() keeps. A plain loop, not a
     * regex: a regex for trailing spaces takes quadratic time on a long run of spaces inside the text.
     */
    static String trimSpaces(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && isSpace(value.charAt(start))) {
            start++;
        }
        while (end > start && isSpace(value.charAt(end - 1))) {
            end--;
        }
        return value.substring(start, end);
    }

    // the characters of [\p{Z}\s]
    private static boolean isSpace(char c) {
        switch (Character.getType(c)) {
            case Character.SPACE_SEPARATOR, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR:
                return true;
            default:
                return c == ' ' || c == '\t' || c == '\n' || c == '\u000B' || c == '\f' || c == '\r';
        }
    }
}
