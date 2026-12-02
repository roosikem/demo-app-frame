package com.demo.ejb.faceframe;

import java.util.Map;

/**
 * Everything loaded from the two tables.
 *
 * @param stencils the list of stencils and stickers ({@code stencils.json})
 * @param settings the editor settings ({@code face-frame-settings.json}), {@code null} if there are none
 * @param images   the PNG images by path, e.g. {@code img-star-ring.png} or {@code stickers/heart.png}
 */
public record StencilData(StencilJson stencils, StencilJson settings, Map<String, StencilFile> images) {

    public StencilData {
        images = Map.copyOf(images);
    }
}
