package com.learnhub.repository;

import com.learnhub.domain.CourseReview;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {

    Optional<CourseReview> findByCourseIdAndUserId(Long courseId, Long userId);

    /** Reviews with a comment first, then the most recent. */
    @Query("select r from CourseReview r join fetch r.user where r.course.id = :courseId "
            + "order by case when r.comment is null then 1 else 0 end, r.updatedAt desc")
    List<CourseReview> latest(@Param("courseId") Long courseId, Pageable page);

    /** [average, count] of a course's ratings; average is null without review. */
    @Query("select avg(r.rating), count(r) from CourseReview r where r.course.id = :courseId")
    List<Object[]> stats(@Param("courseId") Long courseId);

    /** [rating, count] pairs for the ratings that exist. */
    @Query("select r.rating, count(r) from CourseReview r where r.course.id = :courseId group by r.rating")
    List<Object[]> distribution(@Param("courseId") Long courseId);

    @Modifying
    @Query("delete from CourseReview r where r.course.id = :courseId")
    int deleteByCourseId(@Param("courseId") Long courseId);
}
