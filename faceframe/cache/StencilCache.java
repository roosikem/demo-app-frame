package com.demo.ejb.faceframe.cache;

import com.demo.ejb.faceframe.record.StencilData;
import com.demo.ejb.faceframe.record.StencilFile;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.Optional;

/**
 * In-memory store of the FaceFrame stencils, settings and images, filled by {@link StencilRefreshJob}.
 */
@ApplicationScoped
public class StencilCache {

    /** {@code null} until loaded once. */
    private volatile StencilData data;

    /** Replaces everything at once. */
    public void store(StencilData newData) {
        data = newData;
    }

    public Optional<StencilFile> getStencils() {
        return Optional.ofNullable(data).map(StencilData::stencils);
    }

    public Optional<StencilFile> getSettings() {
        return Optional.ofNullable(data).map(StencilData::settings);
    }

    /** @param id the row id, e.g. {@code "12"}, for a stencil or a sticker */
    public Optional<StencilFile> getImage(String id) {
        return Optional.ofNullable(data).map(d -> d.images().get(id));
    }

    /** {@code false} until the data has been loaded once. */
    public boolean isLoaded() {
        return data != null;
    }
}
