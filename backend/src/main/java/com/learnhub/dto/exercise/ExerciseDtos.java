package com.learnhub.dto.exercise;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Code exercise of a lesson. */
public final class ExerciseDtos {

    private ExerciseDtos() {
    }

    /** The trainer's form. */
    public record ExerciseRequest(@NotBlank @Size(max = 4_000) String instructions, @NotNull @Size(max = 20_000) String starterCode,
                                  @NotBlank @Size(max = 20_000) String tests, @Size(max = 20_000) String solution) {}

    /** What the trainer edits. */
    public record ExerciseDto(Long lessonId, String instructions, String starterCode, String tests, String solution) {}

    /**
     * What a learner gets: {@code exists} false when the lesson has no exercise; {@code myCode} their last code;
     * {@code solution} only once they passed.
     */
    public record LearnerExerciseDto(Long lessonId, boolean exists, String instructions, String starterCode, String tests,
                                     String myCode, boolean passed, String solution) {
        public static LearnerExerciseDto none(Long lessonId) {
            return new LearnerExerciseDto(lessonId, false, null, null, null, null, false, null);
        }
    }

    /** Saving the code; {@code passed} is what the browser's test run reported. */
    public record SubmissionRequest(@NotNull @Size(max = 20_000) String code, boolean passed) {}
}
