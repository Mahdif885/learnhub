package com.learnhub.api;

import com.learnhub.dto.course.LessonDto;
import com.learnhub.dto.course.LessonRequest;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.CourseAuthoringService;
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
 * </pre>
 */
@Component
@Path("/trainer/lessons")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed({"FORMATEUR", "ADMIN"})
public class TrainerLessonResource {

    private final CourseAuthoringService authoring;
    private final CurrentUser currentUser;

    public TrainerLessonResource(CourseAuthoringService authoring, CurrentUser currentUser) {
        this.authoring = authoring;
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
}
