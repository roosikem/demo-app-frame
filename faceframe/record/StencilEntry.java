package com.demo.ejb.faceframe.record;

import jakarta.json.bind.annotation.JsonbPropertyOrder;

import java.util.List;

/**
 * A premade stencil in {@code stencils.json}, e.g.
 * {@code {"id":"12","file":"image/12.png","label":"Laurel","category":"Awards","tags":["gold"]}}.
 *
 * @param tags {@code null} when there are none (then left out of the JSON)
 */
@JsonbPropertyOrder({"id", "file", "label", "category", "tags"})
public record StencilEntry(String id, String file, String label, String category, List<String> tags) {
}
