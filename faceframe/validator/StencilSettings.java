package com.demo.ejb.faceframe.validator;

import com.demo.ejb.faceframe.exception.StencilException;

import java.nio.charset.StandardCharsets;

/**
 * {@code face-frame-settings.json}: editor settings the operations team can change without a frontend release, e.g.
 * <pre>
 * { "features": { "stickers": true, "textMove": false },
 *   "badgeMovement": { "restrictOnText": true },
 *   "stickerEmojis": [], "download": { "size": 2048 } }
 * </pre>
 * PostgreSQL builds the JSON from the rows (see FaceFrameSettingRepository) and it is passed on unchanged, so a new
 * setting needs no backend change. The editor checks names, types and ranges: it ignores unknown settings and uses
 * its own value for a wrong one. Everything in the table can be read in the browser.
 */
public final class StencilSettings {

    private static final String FILE_NAME = "face-frame-settings.json";
    /** Settings are a few hundred bytes; anything larger is a mistake and would slow down every editor page. */
    public static final int MAX_BYTES = 16 * 1024;

    private StencilSettings() {
    }

    /**
     * @return the JSON text, unchanged
     * @throws StencilException when it is larger than {@link #MAX_BYTES} (counted in UTF-8 bytes, as sent); the caller
     *                          then serves no settings (the editor uses its own) and keeps the stencils
     */
    public static String check(String json) throws StencilException {
        if (json.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new StencilException(FILE_NAME + ": larger than " + MAX_BYTES / 1024 + " KB");
        }
        return json;
    }
}
