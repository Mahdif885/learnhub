package com.learnhub.api;

import com.learnhub.dto.NotificationListDto;
import com.learnhub.dto.certificate.CertificateDto;
import com.learnhub.dto.dashboard.LearnerDashboardDto;
import com.learnhub.dto.course.EnrollmentDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.CertificateService;
import com.learnhub.service.DashboardService;
import com.learnhub.service.LearningService;
import com.learnhub.service.RealtimeNotifier;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Data of the signed-in user.
 *
 * <pre>
 * GET /api/me/dashboard      learner home page
 * GET /api/me/enrollments    my courses, most recently opened first
 * GET /api/me/certificates   my certificates, newest first
 * GET /api/me/notifications?limit=30        saved notifications, newest first, with the unread count
 * POST /api/me/notifications/read-all       mark them all read
 * </pre>
 */
@Component
@Path("/me")
@Produces(MediaType.APPLICATION_JSON)
public class MeResource {

    private final LearningService learning;
    private final CertificateService certificates;
    private final RealtimeNotifier notifier;
    private final DashboardService dashboards;
    private final CurrentUser currentUser;

    public MeResource(LearningService learning, CertificateService certificates, RealtimeNotifier notifier,
                      DashboardService dashboards, CurrentUser currentUser) {
        this.learning = learning;
        this.certificates = certificates;
        this.notifier = notifier;
        this.dashboards = dashboards;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/dashboard")
    public LearnerDashboardDto dashboard() {
        return dashboards.learner(currentUser.get());
    }

    @GET
    @Path("/notifications")
    public NotificationListDto notifications(@QueryParam("limit") @DefaultValue("30") int limit) {
        return notifier.list(currentUser.id(), limit);
    }

    @POST
    @Path("/notifications/read-all")
    public Response markAllRead() {
        notifier.markAllRead(currentUser.id());
        return Response.noContent().build();
    }

    @GET
    @Path("/certificates")
    public List<CertificateDto> certificates() {
        return certificates.mine(currentUser.get());
    }

    @GET
    @Path("/enrollments")
    public List<EnrollmentDto> enrollments() {
        return learning.myEnrollments(currentUser.get());
    }
}
