package com.learnhub.api;

import com.learnhub.dto.liveclass.LiveClassDto;
import com.learnhub.dto.liveclass.LiveClassListDto;
import com.learnhub.dto.liveclass.LiveClassRequest;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.LiveClassService;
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

/**
 * Virtual classes of a course (video meetings in Jitsi Meet rooms).
 * <pre>
 * GET    /api/courses/{courseId}/live-classes        learners of the course and its editors: {upcoming, past, canSchedule}
 * POST   /api/courses/{courseId}/live-classes        trainer or admin: {title, description, startsAt, durationMinutes} -> 201,
 *                                                    notifies every learner (LIVE_CLASS_SCHEDULED)
 * DELETE /api/courses/{courseId}/live-classes/{id}   trainer or admin -> 204
 * </pre>
 * A learner's classes to come: GET /api/me/live-classes ({@link MeResource}). A trainer's: in GET /api/trainer/dashboard.
 */
@Component
@Path("/courses/{courseId}/live-classes")
@Produces(MediaType.APPLICATION_JSON)
public class LiveClassResource {

    private final LiveClassService liveClasses;
    private final CurrentUser currentUser;

    public LiveClassResource(LiveClassService liveClasses, CurrentUser currentUser) {
        this.liveClasses = liveClasses;
        this.currentUser = currentUser;
    }

    @GET
    public LiveClassListDto list(@PathParam("courseId") Long courseId) {
        return liveClasses.list(courseId, currentUser.get());
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response schedule(@PathParam("courseId") Long courseId, @Valid @NotNull LiveClassRequest request) {
        LiveClassDto created = liveClasses.schedule(courseId, request, currentUser.get());
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @DELETE
    @Path("/{id}")
    public Response cancel(@PathParam("courseId") Long courseId, @PathParam("id") Long id) {
        liveClasses.cancel(courseId, id, currentUser.get());
        return Response.noContent().build();
    }
}
