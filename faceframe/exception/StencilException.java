package com.demo.ejb.faceframe.exception;

import java.util.regex.Pattern;

/**
 * A stencil, sticker or settings value that does not meet the rules.
 */
public class StencilException extends Exception {

    private static final long serialVersionUID = 1L;

    private static final Pattern NOT_PRINTABLE = Pattern.compile("[\\p{Cc}\\p{Cf}\\p{Zl}\\p{Zp}]");
    private static final int MAX_NAME_IN_MESSAGE = 100;

    public StencilException(String message) {
        super(message);
    }

    public StencilException(String message, Throwable cause) {
        super(message, cause);
    }

    /** Texts from the database can contain anything: no line breaks or control characters in the log, and kept short. */
    public static String printable(String text) {
        String cleaned = NOT_PRINTABLE.matcher(text).replaceAll("?");
        return cleaned.length() > MAX_NAME_IN_MESSAGE ? cleaned.substring(0, MAX_NAME_IN_MESSAGE) + "..." : cleaned;
    }

    /** The database's own message, e.g. relation "..." does not exist; the outer ones only quote the query. */
    public static String rootMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return printable(String.valueOf(root.getMessage()));
    }
}
