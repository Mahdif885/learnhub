package com.learnhub.service;

import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.MediaFile;
import com.learnhub.domain.Role;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.LessonRepository;
import com.learnhub.repository.MediaFileRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Decides who may download or stream a stored file.
 *
 * <ul>
 *   <li>Thumbnail of a published course: everyone, even signed out (catalog images)</li>
 *   <li>The uploader and administrators: always</li>
 *   <li>Otherwise: users allowed to open at least one lesson using the file</li>
 * </ul>
 */
@Service
@Transactional(readOnly = true)
public class MediaAccessService {

    private final CourseRepository courses;
    private final LessonRepository lessons;
    private final CourseAccess access;
    private final MediaFileRepository mediaFiles;

    public MediaAccessService(CourseRepository courses, LessonRepository lessons, CourseAccess access,
                              MediaFileRepository mediaFiles) {
        this.courses = courses;
        this.lessons = lessons;
        this.access = access;
        this.mediaFiles = mediaFiles;
    }

    /** Loads a file and checks the current user may read it (user may be null on the public thumbnail path). */
    public MediaFile readable(Long mediaId, AppUserPrincipal user) {
        MediaFile media = mediaFiles.findById(mediaId).orElseThrow(() -> ApiException.notFound("Fichier introuvable"));
        requireRead(media, user);
        return media;
    }

    private void requireRead(MediaFile media, AppUserPrincipal user) {
        if (courses.existsByThumbnailIdAndStatus(media.getId(), CourseStatus.PUBLISHED)) {
            return;
        }
        if (user == null) {
            throw ApiException.unauthorized("Connectez-vous pour accéder à ce fichier");
        }
        if (user.role() == Role.ADMIN || media.getUploadedBy().getId().equals(user.id())) {
            return;
        }
        boolean viaLesson = lessons.findByMediaId(media.getId()).stream().anyMatch(l -> access.canOpenLesson(l, user));
        if (!viaLesson) {
            throw ApiException.forbidden("Vous n'avez pas accès à ce fichier");
        }
    }
}
