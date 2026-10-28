package com.learnhub.api;

import com.learnhub.dto.quiz.AttemptDto;
import com.learnhub.dto.quiz.QuizInfoDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.QuizTakingService;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

/**
 * <pre>
 * GET  /api/quizzes/{id}            rules, my attempts, whether I can start   (connected)
 * POST /api/quizzes/{id}/attempts   start, or resume the attempt in progress   (enrolled learners)
 * </pre>
 */
@Component
@Path("/quizzes")
@Produces(MediaType.APPLICATION_JSON)
public class QuizResource {

    private final QuizTakingService taking;
    private final CurrentUser currentUser;

    public QuizResource(QuizTakingService taking, CurrentUser currentUser) {
        this.taking = taking;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/{id}")
    public QuizInfoDto info(@PathParam("id") Long id) {
        return taking.info(id, currentUser.get());
    }

    @POST
    @Path("/{id}/attempts")
    public AttemptDto start(@PathParam("id") Long id) {
        return taking.start(id, currentUser.get());
    }
}
