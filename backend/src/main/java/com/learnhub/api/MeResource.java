package com.learnhub.api;

import com.learnhub.dto.note.NoteDto;
import com.learnhub.service.NoteService;
import com.learnhub.service.LiveClassService;
import com.learnhub.dto.liveclass.LiveClassDto;
import com.learnhub.dto.AuthResponse;
import com.learnhub.dto.UserDto;
import com.learnhub.dto.account.ChangePasswordRequest;
import com.learnhub.dto.account.ProfileRequest;
import com.learnhub.service.AccountService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.PUT;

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
 * PUT  /api/me/profile                      {firstName, lastName, bio} -> UserDto
 * PUT  /api/me/password                     {currentPassword, newPassword} -> AuthResponse (new token; other sessions end)
 * POST /api/me/verification-email           send the address verification link again -> 204
 * GET  /api/me/notes?courseId=              my lesson notes in a course, in programme order
 * GET  /api/me/live-classes                 virtual classes to come in the courses I follow, soonest first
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
    private final AccountService accounts;
    private final NoteService notes;
    private final LiveClassService liveClasses;
    private final CurrentUser currentUser;

    public MeResource(LearningService learning, CertificateService certificates, RealtimeNotifier notifier,
                      DashboardService dashboards, AccountService accounts, NoteService notes, LiveClassService liveClasses,
                      CurrentUser currentUser) {
        this.liveClasses = liveClasses;
        this.notes = notes;
        this.accounts = accounts;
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

    @PUT
    @Path("/profile")
    @Consumes(MediaType.APPLICATION_JSON)
    public UserDto updateProfile(@Valid @NotNull ProfileRequest request) {
        return accounts.updateProfile(currentUser.get(), request);
    }

    @PUT
    @Path("/password")
    @Consumes(MediaType.APPLICATION_JSON)
    public AuthResponse changePassword(@Valid @NotNull ChangePasswordRequest request) {
        return accounts.changePassword(currentUser.get(), request);
    }

    @POST
    @Path("/verification-email")
    public Response resendVerification() {
        accounts.resendVerification(currentUser.get());
        return Response.noContent().build();
    }

    @GET
    @Path("/notes")
    public List<NoteDto> notes(@QueryParam("courseId") Long courseId) {
        if (courseId == null) {
            throw com.learnhub.exception.ApiException.badRequest("courseId est obligatoire");
        }
        return notes.forCourse(courseId, currentUser.get());
    }

    @GET
    @Path("/live-classes")
    public List<LiveClassDto> liveClasses() {
        return liveClasses.mine(currentUser.get());
    }

    @GET
    @Path("/enrollments")
    public List<EnrollmentDto> enrollments() {
        return learning.myEnrollments(currentUser.get());
    }
}
