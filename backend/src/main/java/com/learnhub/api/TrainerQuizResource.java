package com.learnhub.api;

import com.learnhub.dto.quiz.QuizEditorDto;
import com.learnhub.dto.quiz.QuizRequest;
import com.learnhub.dto.quiz.QuizResultsDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.QuizAuthoringService;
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
 * Quiz editing and results. Creation is POST /api/trainer/modules/{id}/quizzes ({@link TrainerModuleResource}).
 *
 * <pre>
 * GET    /api/trainer/quizzes/{id}           quiz with correct answers
 * PUT    /api/trainer/quizzes/{id}           save the whole quiz
 * DELETE /api/trainer/quizzes/{id}           delete (409 once taken)
 * GET    /api/trainer/quizzes/{id}/results   statistics and attempts
 * </pre>
 */
@Component
@Path("/trainer/quizzes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed({"FORMATEUR", "ADMIN"})
public class TrainerQuizResource {

    private final QuizAuthoringService authoring;
    private final CurrentUser currentUser;

    public TrainerQuizResource(QuizAuthoringService authoring, CurrentUser currentUser) {
        this.authoring = authoring;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/{id}")
    public QuizEditorDto get(@PathParam("id") Long id) {
        return authoring.get(id, currentUser.get());
    }

    @PUT
    @Path("/{id}")
    public QuizEditorDto update(@PathParam("id") Long id, @Valid @NotNull QuizRequest request) {
        return authoring.update(id, request, currentUser.get());
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        authoring.delete(id, currentUser.get());
        return Response.noContent().build();
    }

    @GET
    @Path("/{id}/results")
    public QuizResultsDto results(@PathParam("id") Long id) {
        return authoring.results(id, currentUser.get());
    }
}
