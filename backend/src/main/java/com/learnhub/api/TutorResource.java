package com.learnhub.api;

import com.learnhub.dto.tutor.TutorMessageDto;
import com.learnhub.dto.tutor.TutorQuestionAccepted;
import com.learnhub.dto.tutor.TutorQuestionRequest;
import com.learnhub.dto.tutor.TutorStatusDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.TutorService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AI tutor of a course.
 * <pre>
 * GET    /api/tutor/status                         {enabled, model, maxQuestionLength}
 * GET    /api/tutor/courses/{courseId}/messages    my conversation, oldest first
 * POST   /api/tutor/courses/{courseId}/messages    {question, lessonId?} -> 202 {question, replyId};
 *                                                  the answer is streamed on /user/queue/tutor
 * DELETE /api/tutor/courses/{courseId}/messages    clear my conversation -> 204
 * </pre>
 */
@Component
@Path("/tutor")
@Produces(MediaType.APPLICATION_JSON)
public class TutorResource {

    private final TutorService tutor;
    private final CurrentUser currentUser;

    public TutorResource(TutorService tutor, CurrentUser currentUser) {
        this.tutor = tutor;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/status")
    public TutorStatusDto status() {
        return tutor.status();
    }

    @GET
    @Path("/courses/{courseId}/messages")
    public List<TutorMessageDto> history(@PathParam("courseId") Long courseId) {
        return tutor.history(courseId, currentUser.get());
    }

    @POST
    @Path("/courses/{courseId}/messages")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response ask(@PathParam("courseId") Long courseId, @Valid @NotNull TutorQuestionRequest request) {
        TutorQuestionAccepted accepted = tutor.ask(courseId, request, currentUser.get());
        return Response.accepted(accepted).build();
    }

    @DELETE
    @Path("/courses/{courseId}/messages")
    public Response clear(@PathParam("courseId") Long courseId) {
        tutor.clear(courseId, currentUser.get());
        return Response.noContent().build();
    }
}
