package com.demo.ejb.faceframe.record;

import jakarta.json.bind.annotation.JsonbPropertyOrder;

import java.util.List;

/**
 * {@code stencils.json}, the list the editor loads; JSON-B writes it (fields in this order, null ones left out).
 *
 * @param stickers {@code null} when there are none (then left out of the JSON)
 */
@JsonbPropertyOrder({"version", "stencils", "stickers"})
public record StencilList(int version, List<StencilEntry> stencils, List<StickerEntry> stickers) {

    public static final int VERSION = 1;
}
