package com.demo.ejb.faceframe.repository;

import com.demo.ejb.faceframe.entity.FaceFrameStencil;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

@Stateless
public class FaceFrameStencilRepository {

    @PersistenceContext(unitName = "profilecompPU")
    private EntityManager em;

    /** Active stencils and stickers in display order, with their images. */
    public List<FaceFrameStencil> findActive() {
        return em.createNamedQuery(FaceFrameStencil.GET_ACTIVE, FaceFrameStencil.class)
                .setHint(StencilQueries.TIMEOUT_HINT, StencilQueries.TIMEOUT_MS)
                .getResultList();
    }
}
