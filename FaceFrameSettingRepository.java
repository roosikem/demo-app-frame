package com.demo.ejb.faceframe.repository;

import com.demo.ejb.faceframe.entity.FaceFrameSetting;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

@Stateless
public class FaceFrameSettingRepository {

    @PersistenceContext(unitName = "profilecompPU")
    private EntityManager em;

    public List<FaceFrameSetting> findAll() {
        return em.createNamedQuery(FaceFrameSetting.GET_ALL, FaceFrameSetting.class)
                .setHint(StencilQueries.TIMEOUT_HINT, StencilQueries.TIMEOUT_MS)
                .getResultList();
    }
}
