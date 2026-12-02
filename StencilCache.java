package com.demo.ejb.faceframe;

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

    public Optional<StencilJson> getStencils() {
        return Optional.ofNullable(data).map(StencilData::stencils);
    }

    public Optional<StencilJson> getSettings() {
        return Optional.ofNullable(data).map(StencilData::settings);
    }

    public Optional<StencilFile> getImage(String path) {
        return Optional.ofNullable(data).map(d -> d.images().get(path));
    }

    /** {@code false} until the data has been loaded once. */
    public boolean isLoaded() {
        return data != null;
    }
}
