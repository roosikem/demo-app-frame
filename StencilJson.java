package com.demo.ejb.faceframe;

import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;
import jakarta.json.JsonValue;

import java.nio.charset.StandardCharsets;

/**
 * The stencil list or the settings as a JSON-P object; the REST layer writes it as JSON. JSON-P objects cannot be
 * changed, so all requests can share it.
 *
 * @param etag changes with the content, used as HTTP entity tag
 */
public record StencilJson(JsonObject content, String etag) {

    public StencilJson {
        content = withoutNulls(content);
    }

    static StencilJson of(JsonObject content) {
        // the etag is made from what is sent: without the null fields
        JsonObject sent = withoutNulls(content);
        return new StencilJson(sent, StencilFile.hash(sent.toString().getBytes(StandardCharsets.UTF_8)));
    }

    /** Keeps the order. Fields that are null are left out, as the editor treats them like missing ones. */
    private static JsonObject withoutNulls(JsonObject object) {
        JsonObjectBuilder copy = Json.createObjectBuilder();
        object.forEach((name, value) -> {
            if (value.getValueType() != JsonValue.ValueType.NULL) {
                copy.add(name, withoutNulls(value));
            }
        });
        return copy.build();
    }

    private static JsonValue withoutNulls(JsonValue value) {
        return switch (value.getValueType()) {
            case OBJECT -> withoutNulls(value.asJsonObject());
            case ARRAY -> {
                JsonArrayBuilder copy = Json.createArrayBuilder();
                value.asJsonArray().forEach(item -> copy.add(withoutNulls(item)));
                yield copy.build();
            }
            default -> value;
        };
    }
}
