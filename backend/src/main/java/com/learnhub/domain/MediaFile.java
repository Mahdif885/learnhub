package com.learnhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Metadata of a file stored in MinIO (video, PDF, image...).
 * The binary content lives in the object store under {@link #objectKey}, never in the database.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "media_files")
public class MediaFile extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String objectKey;

    @Column(nullable = false)
    private String originalName;

    @Column(nullable = false, length = 150)
    private String contentType;

    @Column(nullable = false)
    private long size;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by_id", nullable = false)
    private User uploadedBy;
}
