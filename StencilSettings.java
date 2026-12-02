package com.demo.ejb.faceframe;

import com.demo.ejb.faceframe.entity.FaceFrameSetting;
import jakarta.json.Json;
import jakarta.json.JsonObject;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.StringJoiner;

/**
 * Builds {@code face-frame-settings.json} from the rows of face_frame_setting and checks it: editor settings the
 * operations team can change without a frontend release, e.g.
 * <pre>
 * { "features": { "stickers": true, "textMove": false },
 *   "badgeMovement": { "restrictOnText": true },
 *   "stickerEmojis": [], "download": { "size": 2048 } }
 * </pre>
 * All settings are passed on, so a new one needs no backend change. The editor checks names, types and ranges: it
 * ignores unknown settings and uses its own value for a wrong one. Everything in the table can be read in the browser.
 */
final class StencilSettings {

    static final String FILE_NAME = "face-frame-settings.json";
    /** Settings are a few hundred bytes; anything larger is a mistake. */
    static final int MAX_BYTES = 16 * 1024;

    private StencilSettings() {
    }

    /** One JSON object with a field per row. */
    static JsonObject check(List<FaceFrameSetting> settings) throws StencilException {
        // the values are jsonb, so the database has already checked that each one is valid JSON
        StringJoiner json = new StringJoiner(",", "{", "}");
        for (FaceFrameSetting setting : settings) {
            json.add(Json.createValue(setting.getName()) + ":" + setting.getValue());
        }
        return check(json.toString());
    }

    /**
     * @throws StencilException when this is not a JSON object, or it is too large or nested too deep; the caller then
     *                          serves no settings (the editor uses its own) and keeps the stencils
     */
    static JsonObject check(String settings) throws StencilException {
        if (settings.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new StencilException(FILE_NAME + ": larger than " + MAX_BYTES / 1024 + " KB");
        }
        return JsonObjects.parse(settings, FILE_NAME);
    }
}
