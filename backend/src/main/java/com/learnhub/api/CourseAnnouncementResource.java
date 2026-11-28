package com.learnhub.api;

import com.learnhub.dto.announcement.AnnouncementDto;
import com.learnhub.dto.announcement.AnnouncementListDto;
import com.learnhub.dto.announcement.AnnouncementRequest;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.AnnouncementService;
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
 * Course announcements.
 * <pre>
 * GET    /api/courses/{courseId}/announcements        enrolled learners and course editors, newest first
 * POST   /api/courses/{courseId}/announcements        trainer or admin: {title, body, email} -> 201, notifies every learner
 * DELETE /api/courses/{courseId}/announcements/{id}   trainer or admin -> 204
 * </pre>
 */
@Component
@Path("/courses/{courseId}/announcements")
@Produces(MediaType.APPLICATION_JSON)
public class CourseAnnouncementResource {

    private final AnnouncementService announcements;
    private final CurrentUser currentUser;

    public CourseAnnouncementResource(AnnouncementService announcements, CurrentUser currentUser) {
        this.announcements = announcements;
        this.currentUser = currentUser;
    }

    @GET
    public AnnouncementListDto list(@PathParam("courseId") Long courseId) {
        return announcements.list(courseId, currentUser.get());
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response post(@PathParam("courseId") Long courseId, @Valid @NotNull AnnouncementRequest request) {
        AnnouncementDto created = announcements.post(courseId, request, currentUser.get());
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("courseId") Long courseId, @PathParam("id") Long id) {
        announcements.delete(courseId, id, currentUser.get());
        return Response.noContent().build();
    }
}
