package com.demo.ejb.faceframe;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Lock;
import jakarta.ejb.LockType;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;

import java.util.concurrent.atomic.AtomicBoolean;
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

    private final AtomicBoolean running = new AtomicBoolean();

    @Inject
    StencilDbLoader loader;

    @Inject
    StencilCache cache;

    @PostConstruct
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    void onStart() {
        refresh();
    }

    /**
     * Loads everything again. Errors are logged, not thrown: the data already in the cache stays and the next call
     * tries again. A call while another one is running is skipped. READ lock: otherwise that call would wait and
     * then fail with a timeout.
     */
    @Lock(LockType.READ)
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public void refresh() {
        if (!running.compareAndSet(false, true)) {
            LOG.info("Stencil refresh skipped, another one is still running");
            return;
        }
        try {
            cache.store(loader.load(cache.getSettings().orElse(null)));
        } catch (StencilException | RuntimeException e) {
            LOG.severe(() -> "Stencils not loaded from the database, "
                    + (cache.isLoaded() ? "the previous ones stay" : "only the built-in stencils are available")
                    + "; the next refresh tries again: " + StencilException.rootMessage(e));
            LOG.log(Level.FINE, "Stencil load failure", e);
        } finally {
            running.set(false);
        }
    }
}
