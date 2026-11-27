package com.learnhub.dto.announcement;

import com.learnhub.domain.CourseAnnouncement;

import java.time.Instant;

/** @param recipients learners notified; only shown to course editors (null for learners) */
public record AnnouncementDto(Long id, String title, String body, String authorName, Instant createdAt,
                              Integer recipients, boolean emailed) {

    public static AnnouncementDto from(CourseAnnouncement a, boolean editor) {
        return new AnnouncementDto(a.getId(), a.getTitle(), a.getBody(), a.getAuthor().getFullName(), a.getCreatedAt(),
                editor ? a.getRecipients() : null, a.isEmailed());
    }
}
