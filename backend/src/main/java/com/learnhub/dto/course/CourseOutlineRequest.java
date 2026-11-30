package com.learnhub.dto.course;

import com.learnhub.domain.CourseLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Ask the AI for the plan of a course.
 *
 * @param topic    what the course is about ("Les bases de SQL pour analyser des ventes")
 * @param audience who it is for and what they already know, optional
 * @param modules  modules wanted, 2 to 6
 */
public record CourseOutlineRequest(@NotBlank @Size(max = 200) String topic, @Size(max = 300) String audience,
                                   @NotNull CourseLevel level, @Min(2) @Max(6) int modules) {
}
