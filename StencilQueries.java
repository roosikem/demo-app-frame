package com.demo.ejb.faceframe.repository;

/**
 * Settings shared by the stencil queries.
 */
final class StencilQueries {

    static final String TIMEOUT_HINT = "jakarta.persistence.query.timeout";
    /**
     * A query that waits longer (e.g. for a table lock) fails, so the refresh ends and the next one can run; reading
     * 10 to 20 images takes well under a second.
     */
    static final int TIMEOUT_MS = 30_000;

    private StencilQueries() {
    }
}
