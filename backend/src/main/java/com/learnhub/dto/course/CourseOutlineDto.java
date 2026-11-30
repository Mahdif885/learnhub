package com.learnhub.dto.course;

import com.learnhub.domain.CourseLevel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * The plan of a course: proposed by the AI (POST /trainer/courses/outline), reviewed and changed by the trainer,
 * then sent back to create the draft (POST /trainer/courses/from-outline). Nothing is saved before that.
 *
 * @param model the model that wrote the plan; ignored when the plan comes back
 */
public record CourseOutlineDto(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 500) String shortDescription,
        @Size(max = 20000) String description,
        @NotNull CourseLevel level,
        @Size(max = 8, message = "8 objectifs au maximum") List<@NotBlank @Size(max = 200) String> objectives,
        @Size(max = 12, message = "12 compétences au maximum") List<@NotBlank @Size(max = 40) String> skills,
        @NotEmpty @Size(max = 10, message = "10 modules au maximum") List<@Valid @NotNull Module> modules,
        String model
) {
    public record Module(@NotBlank @Size(max = 200) String title, @Size(max = 1000) String description,
                         @NotEmpty @Size(max = 12, message = "12 leçons au maximum par module") List<@Valid @NotNull Lesson> lessons) {}

    /** @param summary what the lesson covers, in one or two sentences: the starting point of its text */
    public record Lesson(@NotBlank @Size(max = 200) String title, @Size(max = 1000) String summary) {}
}
