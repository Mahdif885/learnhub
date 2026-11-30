package com.learnhub.dto.liveclass;

import com.learnhub.domain.LiveClass;

import java.time.Instant;

/**
 * A virtual class as listed to the trainer and to the learners of the course.
 *
 * @param joinableAt when the "Rejoindre" button opens for learners: 15 minutes before the start
 * @param joinUrl    address of the meeting room; null for a learner while the room is closed
 *                   (before {@code joinableAt} and once the class is over)
 * @param ended      the planned end has passed
 */
public record LiveClassDto(Long id, Long courseId, String courseTitle, String courseSlug, String title, String description,
                           String hostName, Instant startsAt, int durationMinutes, Instant joinableAt, String joinUrl,
                           boolean ended) {

    public static LiveClassDto from(LiveClass c, Instant joinableAt, String joinUrl, boolean ended) {
        return new LiveClassDto(c.getId(), c.getCourse().getId(), c.getCourse().getTitle(), c.getCourse().getSlug(),
                c.getTitle(), c.getDescription(), c.getHost().getFullName(), c.getStartsAt(), c.getDurationMinutes(),
                joinableAt, joinUrl, ended);
    }
}
