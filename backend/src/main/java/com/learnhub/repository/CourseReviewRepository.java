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

    /** [average, count] of all ratings on a trainer's published courses. */
    @Query("select avg(r.rating), count(r) from CourseReview r where r.course.trainer.id = :trainerId "
            + "and r.course.status = com.learnhub.domain.CourseStatus.PUBLISHED")
    List<Object[]> trainerStats(@Param("trainerId") Long trainerId);

    /** Latest reviews with a comment on a trainer's published courses. */
    @Query("select r from CourseReview r join fetch r.user join fetch r.course c where c.trainer.id = :trainerId "
            + "and c.status = com.learnhub.domain.CourseStatus.PUBLISHED and r.comment is not null order by r.updatedAt desc")
    List<CourseReview> latestForTrainer(@Param("trainerId") Long trainerId, Pageable page);

    /** Every review, newest first, with author and course: the admin moderation list. */
    @Query(value = "select r from CourseReview r join fetch r.user join fetch r.course order by r.updatedAt desc",
            countQuery = "select count(r) from CourseReview r")
    org.springframework.data.domain.Page<CourseReview> moderation(Pageable page);

    /** Same, filtered: {@code like} is matched against the comment, the course title and the author's name. */
    @Query(value = "select r from CourseReview r join fetch r.user u join fetch r.course c where lower(r.comment) like :q "
            + "or lower(c.title) like :q or lower(u.firstName) like :q or lower(u.lastName) like :q order by r.updatedAt desc",
            countQuery = "select count(r) from CourseReview r where lower(r.comment) like :q or lower(r.course.title) like :q "
                    + "or lower(r.user.firstName) like :q or lower(r.user.lastName) like :q")
    org.springframework.data.domain.Page<CourseReview> moderation(@Param("q") String like, Pageable page);
}
