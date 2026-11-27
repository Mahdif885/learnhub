package com.learnhub.api;

import com.learnhub.dto.qa.QuestionDto;
import com.learnhub.dto.qa.QuestionListDto;
import com.learnhub.dto.qa.QuestionRequest;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.QaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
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

/**
 * Questions of a lesson (answers, votes and moderation: {@link QuestionResource}).
 * <pre>
 * GET  /api/lessons/{lessonId}/questions?sort=recent|votes   questions with their answers
 * POST /api/lessons/{lessonId}/questions                     {title, body} -> 201
 * </pre>
 */
@Component
@Path("/lessons/{lessonId}/questions")
@Produces(MediaType.APPLICATION_JSON)
public class LessonQuestionResource {

    private final QaService qa;
    private final CurrentUser currentUser;

    public LessonQuestionResource(QaService qa, CurrentUser currentUser) {
        this.qa = qa;
        this.currentUser = currentUser;
    }

    @GET
    public QuestionListDto list(@PathParam("lessonId") Long lessonId, @QueryParam("sort") @DefaultValue("recent") String sort) {
        return qa.list(lessonId, sort, currentUser.get());
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response ask(@PathParam("lessonId") Long lessonId, @Valid @NotNull QuestionRequest request) {
        QuestionDto created = qa.ask(lessonId, request, currentUser.get());
        return Response.status(Response.Status.CREATED).entity(created).build();
    }
}
