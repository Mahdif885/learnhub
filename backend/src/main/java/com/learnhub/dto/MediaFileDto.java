package com.learnhub.dto;

import com.learnhub.domain.MediaFile;

import java.time.Instant;

/** Uploaded file metadata. {@code contentUrl} is relative to the API base (/api). */
public record MediaFileDto(Long id, String originalName, String contentType, long size, String contentUrl, Instant createdAt) {

    public static MediaFileDto from(MediaFile file) {
        return new MediaFileDto(file.getId(), file.getOriginalName(), file.getContentType(), file.getSize(),
                "/media/" + file.getId() + "/content", file.getCreatedAt());
    }
}
