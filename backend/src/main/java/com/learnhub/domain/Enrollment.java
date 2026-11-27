package com.learnhub.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Links a learner to a course and stores the aggregated progress.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "enrollments",
        uniqueConstraints = @UniqueConstraint(name = "uk_enrollment_user_course", columnNames = {"user_id", "course_id"}))
public class Enrollment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EnrollmentStatus status = EnrollmentStatus.ACTIVE;

    /** 0 to 100, recomputed whenever a lesson is completed or a quiz is passed. */
    @Column(nullable = false)
    private double progressPercent = 0;

    private Instant lastAccessedAt;

    private Instant completedAt;

    /**
     * Last lesson opened, to resume the course. A plain id (no foreign key) so that deleting
     * a lesson never fails because of it; a stale id is ignored when resuming.
     */
    private Long lastLessonId;

    /**
     * How the learner got in: null or FREE (free course, or enrolled before the course became paid),
     * PURCHASE (bought, kept forever) or PREMIUM (valid while the subscription is).
     */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private EnrollmentAccess access;

    @OneToMany(mappedBy = "enrollment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LessonProgress> lessonProgress = new ArrayList<>();

    public Enrollment(User user, Course course) {
        this.user = user;
        this.course = course;
        this.lastAccessedAt = Instant.now();
    }
}
