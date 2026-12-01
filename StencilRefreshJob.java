package com.demo.ejb.faceframe;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;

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
     * Loads everything again. Errors are logged, not thrown: the files already in the cache stay and the next call
     * tries again.
     */
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public void refresh() {
        try {
            cache.store(loader.load());
        } catch (StencilException | RuntimeException e) {
            LOG.severe(() -> "Stencils not loaded from the database, "
                    + (cache.isLoaded() ? "the previous ones stay" : "only the built-in stencils are available")
                    + "; the next refresh tries again: " + StencilException.printable(rootMessage(e)));
            LOG.log(Level.FINE, "Stencil load failure", e);
        }
    }

    /** The database's own message, e.g. relation "..." does not exist; the outer ones only quote the query. */
    private static String rootMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return String.valueOf(root.getMessage());
    }
}
