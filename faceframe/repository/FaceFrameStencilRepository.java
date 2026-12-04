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

    /**
     * Active rows of one kind in display order, with their images. Read per kind with a limit, so many stencils never
     * push out the stickers, and a bad bulk insert (thousands of active 1 MB rows) cannot fill the memory on every
     * refresh.
     *
     * @param kind    stencil or sticker
     * @param maxRows at most this many rows are read
     */
    public List<FaceFrameStencil> findActive(String kind, int maxRows) {
        return em.createNamedQuery(FaceFrameStencil.GET_ACTIVE, FaceFrameStencil.class)
                .setParameter("kind", kind)
                .setMaxResults(maxRows)
                .getResultList();
    }
}
