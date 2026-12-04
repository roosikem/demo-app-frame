package com.demo.ejb.faceframe.validator;

import com.demo.ejb.faceframe.entity.FaceFrameStencil;
import com.demo.ejb.faceframe.exception.StencilException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Checks the id and the texts of a stencil or sticker row before they go to the browser: every user sees them, and the
 * rows are written by hand with SQL. Returns them as the editor needs them (trimmed, tags as a list).
 */
public final class StencilValidator {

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

    private StencilValidator() {
    }

    /** The id as the editor and the image path use it, e.g. "12"; the database gives a positive number. */
    public static String id(FaceFrameStencil row) throws StencilException {
        if (row.getId() == null || row.getId() <= 0) {
            throw new StencilException("id must be a positive number");
        }
        return row.getId().toString();
    }

    public static String label(FaceFrameStencil row) throws StencilException {
        return text(row.getLabel(), MAX_LABEL, "label");
    }

    /** Stencils only. */
    public static String category(FaceFrameStencil row) throws StencilException {
        return text(row.getCategory(), MAX_CATEGORY, "category");
    }

    /** Stencils only: the comma separated tags as a list, empty parts skipped; {@code null} when there are none. */
    public static List<String> tags(FaceFrameStencil row) throws StencilException {
        List<String> tags = tags(row.getTags());
        return tags.isEmpty() ? null : List.copyOf(tags);
    }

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
