package com.demo.ejb.faceframe.record;

import java.util.Map;

/**
 * Everything loaded from the two tables.
 *
 * @param stencils the list of stencils and stickers ({@code stencils.json})
 * @param settings the editor settings ({@code face-frame-settings.json}), {@code null} if there are none
 * @param images   the PNG images by id, e.g. {@code 12} (stencils and stickers have different ids)
 */
public record StencilData(StencilFile stencils, StencilFile settings, Map<String, StencilFile> images) {

    public StencilData {
        images = Map.copyOf(images);
    }
}
