package com.learnhub.live;

import com.learnhub.live.LiveDtos.HostView;
import com.learnhub.live.LiveDtos.StartRequest;
import com.learnhub.security.CurrentUser;
import jakarta.annotation.security.RolesAllowed;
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
 * The trainer's side of a live classroom quiz.
 * <pre>
 * POST /api/live/sessions                           {quizId} -> a new session with its 6-digit code
 * GET  /api/live/sessions/{code}                    state, participants, current question with answers so far
 * POST /api/live/sessions/{code}/next               open the next question (or end after the last)
 * POST /api/live/sessions/{code}/reveal             close the question, show the class's answers
 * POST /api/live/sessions/{code}/end                end now
 * POST /api/live/sessions/{code}/participants/{id}/remove
 * </pre>
 */
@Component
@Path("/live/sessions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed({"FORMATEUR", "ADMIN"})
public class LiveQuizResource {

    private final LiveQuizService live;
    private final CurrentUser currentUser;

    public LiveQuizResource(LiveQuizService live, CurrentUser currentUser) {
        this.live = live;
        this.currentUser = currentUser;
    }

    @POST
    public HostView start(@Valid @NotNull StartRequest request) {
        return live.start(request.quizId(), currentUser.get());
    }

    @GET
    @Path("/{code}")
    public HostView get(@PathParam("code") String code) {
        return live.host(code, currentUser.get());
    }

    @POST
    @Path("/{code}/next")
    public HostView next(@PathParam("code") String code) {
        return live.next(code, currentUser.get());
    }

    @POST
    @Path("/{code}/reveal")
    public HostView reveal(@PathParam("code") String code) {
        return live.reveal(code, currentUser.get());
    }

    @POST
    @Path("/{code}/end")
    public HostView end(@PathParam("code") String code) {
        return live.end(code, currentUser.get());
    }

    @POST
    @Path("/{code}/participants/{id}/remove")
    public HostView remove(@PathParam("code") String code, @PathParam("id") String participantId) {
        return live.remove(code, participantId, currentUser.get());
    }
}
