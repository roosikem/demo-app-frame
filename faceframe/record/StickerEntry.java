package com.demo.ejb.faceframe.record;

import jakarta.json.bind.annotation.JsonbPropertyOrder;

/** An image sticker in {@code stencils.json}, e.g. {@code {"id":"13","file":"stickers/13.png","label":"Heart"}}. */
@JsonbPropertyOrder({"id", "file", "label"})
public record StickerEntry(String id, String file, String label) {
}
