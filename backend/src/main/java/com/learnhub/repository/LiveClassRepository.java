package com.learnhub.repository;

import com.learnhub.domain.LiveClass;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface LiveClassRepository extends JpaRepository<LiveClass, Long> {

    @Query("select c from LiveClass c join fetch c.host where c.course.id = :courseId order by c.startsAt asc")
    List<LiveClass> forCourse(@Param("courseId") Long courseId);

    long countByCourseIdAndStartsAtAfter(Long courseId, Instant after);

    /** Classes starting after {@code after} in the courses a learner is enrolled in, soonest first. */
    @Query("select c from LiveClass c join fetch c.course join fetch c.host where c.startsAt > :after "
            + "and c.course.id in (select e.course.id from Enrollment e where e.user.id = :userId) order by c.startsAt asc")
    List<LiveClass> forLearner(@Param("userId") Long userId, @Param("after") Instant after);

    /** Classes starting after {@code after} in the given courses, soonest first (trainer home page). */
    @Query("select c from LiveClass c join fetch c.course join fetch c.host where c.startsAt > :after "
            + "and c.course.id in :courseIds order by c.startsAt asc")
    List<LiveClass> forCourses(@Param("courseIds") List<Long> courseIds, @Param("after") Instant after);
}
