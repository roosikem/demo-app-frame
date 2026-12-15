package com.demo.ejb.faceframe.record;

import jakarta.json.bind.annotation.JsonbPropertyOrder;

import java.util.List;

/**
 * A premade stencil or an image sticker in {@code stencils.json}, e.g.
 * {@code {"id":"12","file":"image/12.png","label":"Laurel","category":"Awards","tags":["gold"]}} or
 * {@code {"id":"13","file":"image/13.png","label":"Heart"}}.
 *
 * @param category {@code null} for a sticker (then left out of the JSON)
 * @param tags     {@code null} for a sticker or a stencil without tags (then left out of the JSON)
 */
@JsonbPropertyOrder({"id", "file", "label", "category", "tags"})
public record StencilEntry(String id, String file, String label, String category, List<String> tags) {
}
