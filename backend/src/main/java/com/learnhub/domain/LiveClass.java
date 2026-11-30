package com.learnhub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

/**
 * A virtual class: a video meeting the trainer schedules for the learners of a course.
 * The meeting itself happens in a Jitsi Meet room; only its random name is kept here.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "live_classes", indexes = @Index(name = "idx_live_class_course", columnList = "course_id, startsAt"))
public class LiveClass extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "host_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User host;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private Instant startsAt;

    @Column(nullable = false)
    private int durationMinutes;

    /** Name of the meeting room, random so that nobody can guess it from the course. */
    @Column(nullable = false, length = 80)
    private String roomName;

    public Instant endsAt() {
        return startsAt.plusSeconds(durationMinutes * 60L);
    }
}
