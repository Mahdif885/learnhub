package com.learnhub.dto.course;

import java.util.List;

/**
 * Full course page: summary, long description and outline, plus what the current viewer may do.
 *
 * @param thumbnailId media id of the cover image, used by the editor
 * @param enrolled true when the current user is enrolled
 * @param canEdit true for the course trainer and administrators
 * @param progress the viewer's progress when enrolled, null otherwise
 */
public record CourseDetailDto(
        CourseSummaryDto summary,
        String description,
        Long thumbnailId,
        List<ModuleDto> modules,
        boolean enrolled,
        boolean canEdit,
        CourseProgressDto progress,
        List<String> objectives,
        List<String> skills,
        TrainerStats trainerStats,
        com.learnhub.dto.payment.CourseOfferDto offer
) {
    /** Published courses of the trainer and distinct learners enrolled in them. */
    public record TrainerStats(long courses, long learners) {}
}
