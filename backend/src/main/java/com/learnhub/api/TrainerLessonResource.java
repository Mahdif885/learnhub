package com.learnhub.api;

import com.learnhub.dto.course.LessonDto;
import com.learnhub.dto.course.LessonRequest;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.CourseAuthoringService;
import com.learnhub.service.ExerciseService;
import com.learnhub.dto.exercise.ExerciseDtos.ExerciseDto;
import com.learnhub.dto.exercise.ExerciseDtos.ExerciseRequest;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

/**
 * <pre>
 * GET    /api/trainer/lessons/{id}   lesson with content, for the edit form
 * PUT    /api/trainer/lessons/{id}   update
 * DELETE /api/trainer/lessons/{id}   delete
 * GET|PUT|DELETE /api/trainer/lessons/{id}/exercise   the lesson's JavaScript exercise
 * </pre>
 */
@Component
@Path("/trainer/lessons")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed({"FORMATEUR", "ADMIN"})
public class TrainerLessonResource {

    private final CourseAuthoringService authoring;
    private final ExerciseService exercises;
    private final CurrentUser currentUser;

    public TrainerLessonResource(CourseAuthoringService authoring, ExerciseService exercises, CurrentUser currentUser) {
        this.authoring = authoring;
        this.exercises = exercises;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/{id}")
    public LessonDto get(@PathParam("id") Long id) {
        return authoring.lessonForEditor(id, currentUser.get());
    }

    @PUT
    @Path("/{id}")
    public LessonDto update(@PathParam("id") Long id, @Valid @NotNull LessonRequest request) {
        return authoring.updateLesson(id, request, currentUser.get());
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        authoring.deleteLesson(id, currentUser.get());
        return Response.noContent().build();
    }

    @GET
    @Path("/{id}/exercise")
    public ExerciseDto exercise(@PathParam("id") Long id) {
        return exercises.forTrainer(id, currentUser.get());
    }

    @PUT
    @Path("/{id}/exercise")
    public ExerciseDto saveExercise(@PathParam("id") Long id, @Valid @NotNull ExerciseRequest request) {
        return exercises.save(id, request, currentUser.get());
    }

    @DELETE
    @Path("/{id}/exercise")
    public Response deleteExercise(@PathParam("id") Long id) {
        exercises.delete(id, currentUser.get());
        return Response.noContent().build();
    }
}
