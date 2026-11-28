package com.learnhub.live;

import com.learnhub.live.LiveDtos.AnswerRequest;
import com.learnhub.live.LiveDtos.JoinRequest;
import com.learnhub.live.LiveDtos.JoinResponse;
import com.learnhub.live.LiveDtos.PlayerView;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

/**
 * The participants' side, without an account: anyone with the code joins with a nickname and gets a secret
 * participant id that identifies their answers.
 * <pre>
 * GET  /api/live/play/{code}?participantId=…   the session as this participant sees it (polled every second or so)
 * POST /api/live/play/{code}/join              {nickname} -> {participantId, nickname}
 * POST /api/live/play/{code}/answer            {participantId, questionIndex, choiceIds}
 * </pre>
 */
@Component
@Path("/live/play")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@PermitAll
public class LivePlayResource {

    private final LiveQuizService live;

    public LivePlayResource(LiveQuizService live) {
        this.live = live;
    }

    @GET
    @Path("/{code}")
    public PlayerView get(@PathParam("code") String code, @QueryParam("participantId") String participantId) {
        return live.player(code, participantId);
    }

    @POST
    @Path("/{code}/join")
    public JoinResponse join(@PathParam("code") String code, @Valid @NotNull JoinRequest request) {
        return live.join(code, request.nickname());
    }

    @POST
    @Path("/{code}/answer")
    public PlayerView answer(@PathParam("code") String code, @Valid @NotNull AnswerRequest request) {
        return live.answer(code, request);
    }
}
