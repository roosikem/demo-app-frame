package com.demo.ejb.faceframe.record;

import java.util.Map;

/**
 * Everything loaded from the two tables.
 *
 * @param stencils the list of stencils and stickers ({@code stencils.json})
 * @param settings the editor settings ({@code face-frame-settings.json}), {@code null} if there are none
 * @param images   the PNG images by path, e.g. {@code 12.png} or {@code stickers/13.png}
 */
public record StencilData(StencilFile stencils, StencilFile settings, Map<String, StencilFile> images) {

    public StencilData {
        images = Map.copyOf(images);
    }
}
