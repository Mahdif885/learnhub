package com.learnhub.api;

import com.learnhub.dto.qa.AnswerDto;
import com.learnhub.dto.qa.AnswerRequest;
import com.learnhub.dto.qa.InboxItemDto;
import com.learnhub.dto.qa.QuestionDto;
import com.learnhub.dto.qa.VoteDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.QaService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Answers, votes and moderation of lesson questions.
 * <pre>
 * POST   /api/questions/{id}/answers                     {body} -> 201
 * POST   /api/questions/{id}/vote                        toggle "same question" -> {votes, voted}
 * POST   /api/questions/{id}/answers/{answerId}/accept   toggle the solution (author or trainer)
 * DELETE /api/questions/{id}                             author or moderator -> 204
 * DELETE /api/questions/{id}/answers/{answerId}          author or moderator -> 204
 * GET    /api/questions/inbox?unanswered=true            trainer: questions on my courses
 * </pre>
 */
@Component
@Path("/questions")
@Produces(MediaType.APPLICATION_JSON)
public class QuestionResource {

    private final QaService qa;
    private final CurrentUser currentUser;

    public QuestionResource(QaService qa, CurrentUser currentUser) {
        this.qa = qa;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/inbox")
    @RolesAllowed({"FORMATEUR", "ADMIN"})
    public List<InboxItemDto> inbox(@QueryParam("unanswered") @DefaultValue("false") boolean unanswered) {
        return qa.inbox(unanswered, currentUser.get());
    }

    @POST
    @Path("/{id}/answers")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response answer(@PathParam("id") Long id, @Valid @NotNull AnswerRequest request) {
        AnswerDto created = qa.answer(id, request, currentUser.get());
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @POST
    @Path("/{id}/vote")
    public VoteDto vote(@PathParam("id") Long id) {
        return qa.vote(id, currentUser.get());
    }

    @POST
    @Path("/{id}/answers/{answerId}/accept")
    public QuestionDto accept(@PathParam("id") Long id, @PathParam("answerId") Long answerId) {
        return qa.accept(id, answerId, currentUser.get());
    }

    @DELETE
    @Path("/{id}")
    public Response deleteQuestion(@PathParam("id") Long id) {
        qa.deleteQuestion(id, currentUser.get());
        return Response.noContent().build();
    }

    @DELETE
    @Path("/{id}/answers/{answerId}")
    public Response deleteAnswer(@PathParam("id") Long id, @PathParam("answerId") Long answerId) {
        qa.deleteAnswer(id, answerId, currentUser.get());
        return Response.noContent().build();
    }
}
