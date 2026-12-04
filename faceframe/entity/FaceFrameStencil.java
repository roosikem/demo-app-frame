package com.demo.ejb.faceframe.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;

import java.sql.Types;

/**
 * face_frame_stencil: premade stencils and stickers. Read only, the rows are maintained with SQL.
 */
@Entity
@Table(name = "FACE_FRAME_STENCIL")
@NamedQueries(value = {
        @NamedQuery(name = FaceFrameStencil.GET_ACTIVE, query = "SELECT s FROM FaceFrameStencil s WHERE s.active = true AND s.kind = :kind ORDER BY s.sortOrder, s.id")})
public class FaceFrameStencil {

    public static final String GET_ACTIVE = "FaceFrameStencil.getActive";

    /** bigint from the database sequence; the editor gets it as text, e.g. "12" */
    @Id
    @Column(name = "id")
    private Long id;

    /** stencil or sticker */
    @Column(name = "kind")
    private String kind;

    @Column(name = "label")
    private String label;

    @Column(name = "category")
    private String category;

    /** comma separated */
    @Column(name = "tags")
    private String tags;

    /** bytea: @JdbcTypeCode(BINARY) stops @Lob from mapping to a PostgreSQL oid */
    @Lob
    @JdbcTypeCode(Types.BINARY)
    @Column(name = "image")
    private byte[] image;

    @Column(name = "sort_order")
    private int sortOrder;

    @Column(name = "active")
    private boolean active;

    /** Required by JPA. */
    protected FaceFrameStencil() {
    }

    public FaceFrameStencil(Long id, String kind, String label, String category, String tags, byte[] image) {
        this.id = id;
        this.kind = kind;
        this.label = label;
        this.category = category;
        this.tags = tags;
        this.image = image;
    }

    public Long getId() {
        return id;
    }

    public String getKind() {
        return kind;
    }

    public String getLabel() {
        return label;
    }

    public String getCategory() {
        return category;
    }

    public String getTags() {
        return tags;
    }

    public byte[] getImage() {
        return image;
    }
}
