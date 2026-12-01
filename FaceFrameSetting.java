package com.demo.ejb.faceframe.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * face_frame_setting: one row per editor setting. Read only, the rows are maintained with SQL.
 */
@Entity
@Table(name = "FACE_FRAME_SETTING")
@NamedQueries(value = {
        @NamedQuery(name = FaceFrameSetting.GET_ALL, query = "SELECT s FROM FaceFrameSetting s ORDER BY s.name")})
public class FaceFrameSetting {

    public static final String GET_ALL = "FaceFrameSetting.getAll";

    @Id
    @Column(name = "name")
    private String name;

    /** jsonb, as JSON text */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "value")
    private String value;

    /** Required by JPA. */
    protected FaceFrameSetting() {
    }

    public FaceFrameSetting(String name, String value) {
        this.name = name;
        this.value = value;
    }

    public String getName() {
        return name;
    }

    public String getValue() {
        return value;
    }
}
