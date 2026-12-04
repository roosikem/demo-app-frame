package com.demo.ejb.faceframe.cache;

import com.demo.ejb.faceframe.exception.StencilException;
import com.demo.ejb.faceframe.service.FaceFrameService;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Lock;
import jakarta.ejb.LockType;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Loads the stencils and settings from the database at start. There is no timer here: a scheduler calls {@link #refresh()},
 * on every server, because each one has its own cache.
 * <p>
 * No transaction here, the repositories use their own: a database error must not roll back the start of this bean,
 * which would stop the whole application from starting.
 */
@Singleton
@Startup
public class StencilRefreshJob {

    private static final Logger LOG = Logger.getLogger(StencilRefreshJob.class.getName());

    /** start of the refresh that is running, {@code null} if none */
    private final AtomicReference<Instant> running = new AtomicReference<>();

    @Inject
    FaceFrameService loader;

    @Inject
    StencilCache cache;

    @PostConstruct
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    void onStart() {
        try {
            refresh();
        } catch (OutOfMemoryError e) {
            // the application still starts, the next refresh tries again; other errors (e.g. a broken
            // package) stop the deployment, as they should
            LOG.log(Level.SEVERE, "Stencils not loaded at start, only the built-in stencils are available", e);
        }
    }

    /**
     * Loads everything again. Errors are logged, not thrown: the data already in the cache stays and the next call
     * tries again. A call while another one is running is skipped (also while a refresh waits for a table lock: the
     * queries have no timeout). READ lock: otherwise that call would wait and then fail with a timeout.
     */
    @Lock(LockType.READ)
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public void refresh() {
        // the start of the running refresh, read in the same step (it may end right after)
        Instant other = running.compareAndExchange(null, Instant.now());
        if (other != null) {
            LOG.warning(() -> "Stencil refresh skipped, the one started at "
                    + LocalTime.ofInstant(other, ZoneId.systemDefault()).truncatedTo(ChronoUnit.SECONDS)
                    + " is still running");
            return;
        }
        try {
            cache.store(loader.load(cache.getSettings().orElse(null)));
        } catch (RuntimeException e) {
            LOG.severe(() -> "Stencils not loaded from the database, "
                    + (cache.isLoaded() ? "the previous ones stay" : "only the built-in stencils are available")
                    + "; the next refresh tries again: " + StencilException.rootMessage(e));
            LOG.log(Level.FINE, "Stencil load failure", e);
        } finally {
            running.set(null);
        }
    }
}
