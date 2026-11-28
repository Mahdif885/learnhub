package com.learnhub.repository;

import com.learnhub.domain.CourseAnnouncement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface CourseAnnouncementRepository extends JpaRepository<CourseAnnouncement, Long> {

    @Query("select a from CourseAnnouncement a join fetch a.author where a.course.id = :courseId order by a.createdAt desc")
    List<CourseAnnouncement> forCourse(@Param("courseId") Long courseId);

    long countByCourseIdAndCreatedAtAfter(Long courseId, Instant since);
}
