package com.demo.ejb.faceframe;

import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The stencil list or the settings, kept as an object; the REST layer writes it as JSON. Read only, because all
 * requests share it.
 *
 * @param etag changes with the content, used as HTTP entity tag
 */
public record StencilJson(Map<String, Object> content, String etag) {

    public StencilJson {
        content = copyMap(content);
    }

    static StencilJson of(Map<String, Object> content) throws StencilException {
        // the etag is made from what is sent: without the null fields
        Map<String, Object> sent = copyMap(content);
        try (Jsonb jsonb = JsonbBuilder.create()) {
            return new StencilJson(sent, StencilFile.hash(jsonb.toJson(sent).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            // Jsonb.close() declares Exception
            throw new StencilException("JSON cannot be written", e);
        }
    }

    /** Keeps the order of the given map. Fields that are null are left out, so every JSON library writes the same fields. */
    private static Map<String, Object> copyMap(Map<?, ?> map) {
        Map<String, Object> copy = new LinkedHashMap<>();
        map.forEach((key, value) -> {
            if (value != null) {
                copy.put(String.valueOf(key), copyValue(value));
            }
        });
        return Collections.unmodifiableMap(copy);
    }

    private static Object copyValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            return copyMap(map);
        }
        if (value instanceof List<?> list) {
            return list.stream().map(StencilJson::copyValue).toList();
        }
        return value;
    }
}
