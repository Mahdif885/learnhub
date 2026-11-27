package com.learnhub.repository;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

/** Catalog search uses Specifications (CatalogService) for optional filters. */
public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    Optional<Course> findBySlug(String slug);

    boolean existsBySlug(String slug);

    Page<Course> findByStatus(CourseStatus status, Pageable pageable);

    List<Course> findByTrainerIdOrderByUpdatedAtDesc(Long trainerId);

    List<Course> findAllByOrderByUpdatedAtDesc();

    /** Thumbnails of published courses are public images. */
    boolean existsByThumbnailIdAndStatus(Long mediaId, CourseStatus status);

    long countByStatus(CourseStatus status);

    long countByTrainerIdAndStatus(Long trainerId, CourseStatus status);

    boolean existsByCategoryId(Long categoryId);

    List<Course> findByTrainerIdAndStatusOrderByPublishedAtDesc(Long trainerId, CourseStatus status);
}
