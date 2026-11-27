package com.learnhub.api;

import com.learnhub.dto.quiz.AttemptResultDto;
import com.learnhub.dto.quiz.AttemptStateDto;
import com.learnhub.dto.quiz.SubmitRequest;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.QuizTakingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

/**
 * <pre>
 * GET  /api/attempts/{id}          the running attempt, or its result      (owner only)
 * POST /api/attempts/{id}/submit   {answers: [{questionId, choiceIds}]} -> graded result
 * </pre>
 */
@Component
@Path("/attempts")
@Produces(MediaType.APPLICATION_JSON)
public class AttemptResource {

    private final QuizTakingService taking;
    private final CurrentUser currentUser;

    public AttemptResource(QuizTakingService taking, CurrentUser currentUser) {
        this.taking = taking;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/{id}")
    public AttemptStateDto get(@PathParam("id") Long id) {
        return taking.get(id, currentUser.get());
    }

    @POST
    @Path("/{id}/submit")
    @Consumes(MediaType.APPLICATION_JSON)
    public AttemptResultDto submit(@PathParam("id") Long id, @Valid @NotNull SubmitRequest request) {
        return taking.submit(id, request, currentUser.get());
    }
}
