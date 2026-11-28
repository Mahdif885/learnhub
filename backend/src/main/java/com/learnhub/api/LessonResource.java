package com.learnhub.api;

import com.learnhub.dto.note.NoteDto;
import com.learnhub.dto.note.NoteRequest;
import com.learnhub.service.NoteService;
import com.learnhub.service.StudyAidService;
import com.learnhub.service.ExerciseService;
import com.learnhub.dto.exercise.ExerciseDtos.LearnerExerciseDto;
import com.learnhub.dto.exercise.ExerciseDtos.SubmissionRequest;
import com.learnhub.dto.study.StudyAidDto;
import com.learnhub.dto.course.LessonDto;
import com.learnhub.dto.course.ProgressUpdateDto;
import com.learnhub.dto.course.ProgressUpdateRequest;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.LearningService;
import com.learnhub.service.ProgressService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

/**
 * <pre>
 * GET /api/lessons/{id}            open a lesson (enrolled learners, free previews, course editors)
 * PUT /api/lessons/{id}/progress   {positionSeconds, secondsSpent, completed} -> lesson and course progress
 * GET /api/lessons/{id}/note       my private note on the lesson (empty when none)
 * PUT /api/lessons/{id}/note       {content}: save it; blank content deletes it
 * </pre>
 */
@Component
@Path("/lessons")
@Produces(MediaType.APPLICATION_JSON)
public class LessonResource {

    private final LearningService learning;
    private final ProgressService progress;
    private final NoteService notes;
    private final StudyAidService studyAids;
    private final ExerciseService exercises;
    private final CurrentUser currentUser;

    public LessonResource(LearningService learning, ProgressService progress, NoteService notes, StudyAidService studyAids,
                          ExerciseService exercises, CurrentUser currentUser) {
        this.studyAids = studyAids;
        this.exercises = exercises;
        this.notes = notes;
        this.learning = learning;
        this.progress = progress;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/{id}")
    public LessonDto open(@PathParam("id") Long id) {
        return learning.openLesson(id, currentUser.get());
    }

    @PUT
    @Path("/{id}/progress")
    @Consumes(MediaType.APPLICATION_JSON)
    public ProgressUpdateDto updateProgress(@PathParam("id") Long id, @Valid @NotNull ProgressUpdateRequest request) {
        return progress.update(id, request, currentUser.get());
    }

    @GET
    @Path("/{id}/note")
    public NoteDto note(@PathParam("id") Long id) {
        return notes.get(id, currentUser.get());
    }

    @PUT
    @Path("/{id}/note")
    @Consumes(MediaType.APPLICATION_JSON)
    public NoteDto saveNote(@PathParam("id") Long id, @Valid @NotNull NoteRequest request) {
        return notes.save(id, request, currentUser.get());
    }

    /** AI revision material of the lesson (summary, key points, flashcards); {@code available: false} until generated. */
    @GET
    @Path("/{id}/study-aid")
    public StudyAidDto studyAid(@PathParam("id") Long id) {
        return studyAids.get(id, currentUser.get());
    }

    /** Generates it (or refreshes it if the lesson changed); returns the existing one when up to date. */
    @POST
    @Path("/{id}/study-aid")
    public StudyAidDto generateStudyAid(@PathParam("id") Long id) {
        return studyAids.generate(id, currentUser.get());
    }

    /** The lesson's code exercise ({@code exists: false} if none), with the learner's last code. */
    @GET
    @Path("/{id}/exercise")
    public LearnerExerciseDto exercise(@PathParam("id") Long id) {
        return exercises.forLearner(id, currentUser.get());
    }

    /** Saves the learner's code; a first pass marks the lesson completed. */
    @PUT
    @Path("/{id}/exercise/submission")
    public LearnerExerciseDto submit(@PathParam("id") Long id, @Valid @NotNull SubmissionRequest request) {
        return exercises.submit(id, request, currentUser.get());
    }
}
