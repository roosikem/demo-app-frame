package com.demo.ejb.faceframe.repository;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class FaceFrameSettingRepository {

    /**
     * One JSON object with a field per row of face_frame_setting, built by PostgreSQL: the values are jsonb, so the
     * result is valid JSON and Java passes it on without reading it. Null fields are left out at every level (the
     * editor treats them like missing ones); only null rows give {}, an empty table gives SQL NULL.
     */
    private static final String SETTINGS_JSON =
            "select cast(jsonb_strip_nulls(jsonb_object_agg(name, value)) as text) from {h-schema}face_frame_setting";

    @PersistenceContext(unitName = "profilecompPU")
    private EntityManager em;

    /** @return the settings as JSON text, {@code null} when the table is empty */
    public String findAllAsJson() {
        return (String) em.createNativeQuery(SETTINGS_JSON, String.class)
                .getSingleResult();
    }
}
