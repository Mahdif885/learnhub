package com.learnhub.service;

import com.learnhub.domain.MediaFile;
import com.learnhub.dto.MediaFileDto;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.MediaFileRepository;
import com.learnhub.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.Set;

/**
 * Upload and lookup of course media (videos, PDFs, images) stored in MinIO.
 */
@Service
public class MediaService {

    /** Accepted upload types. Extend this list if trainers need other formats. */
    public static final Set<String> ALLOWED_TYPES = Set.of(
            "video/mp4", "video/webm", "video/ogg",
            "application/pdf",
            "image/png", "image/jpeg", "image/webp",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final MediaFileRepository mediaFileRepository;
    private final UserRepository userRepository;
    private final StorageService storage;

    public MediaService(MediaFileRepository mediaFileRepository, UserRepository userRepository, StorageService storage) {
        this.mediaFileRepository = mediaFileRepository;
        this.userRepository = userRepository;
        this.storage = storage;
    }

    @Transactional
    public MediaFileDto upload(Long uploaderId, String originalName, String contentType, InputStream data) {
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw ApiException.badRequest("Unsupported file type: " + contentType);
        }
        String folder = contentType.startsWith("video/") ? "videos"
                : contentType.startsWith("image/") ? "images" : "documents";
        String key = storage.upload(folder, originalName, data, -1, contentType);

        MediaFile file = new MediaFile();
        file.setObjectKey(key);
        file.setOriginalName(originalName);
        file.setContentType(contentType);
        file.setSize(storage.size(key));
        file.setUploadedBy(userRepository.getReferenceById(uploaderId));
        return MediaFileDto.from(mediaFileRepository.save(file));
    }

    @Transactional(readOnly = true)
    public MediaFile get(Long id) {
        return mediaFileRepository.findById(id).orElseThrow(() -> ApiException.notFound("File not found"));
    }

    @Transactional(readOnly = true)
    public MediaFileDto getDto(Long id) {
        return MediaFileDto.from(get(id));
    }
}
