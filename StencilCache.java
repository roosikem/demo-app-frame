package com.demo.ejb.faceframe;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.Map;
import java.util.Optional;

/**
 * In-memory store of the FaceFrame stencil files, filled by {@link StencilRefreshJob}.
 */
@ApplicationScoped
public class StencilCache {

    private volatile Map<String, StencilFile> files = Map.of();
    private volatile boolean loaded;

    /** Replaces all files at once. */
    public void store(Map<String, StencilFile> newFiles) {
        files = Map.copyOf(newFiles);
        loaded = true;
    }

    public Optional<StencilFile> get(String path) {
        return Optional.ofNullable(files.get(path));
    }

    /** {@code false} until the files have been loaded once. */
    public boolean isLoaded() {
        return loaded;
    }
}
