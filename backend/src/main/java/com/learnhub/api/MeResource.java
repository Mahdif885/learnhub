package com.learnhub.api;

import com.learnhub.dto.certificate.CertificateDto;
import com.learnhub.dto.course.EnrollmentDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.CertificateService;
import com.learnhub.service.LearningService;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Data of the signed-in user.
 *
 * <pre>
 * GET /api/me/enrollments    my courses, most recently opened first
 * GET /api/me/certificates   my certificates, newest first
 * </pre>
 */
@Component
@Path("/me")
@Produces(MediaType.APPLICATION_JSON)
public class MeResource {

    private final LearningService learning;
    private final CertificateService certificates;
    private final CurrentUser currentUser;

    public MeResource(LearningService learning, CertificateService certificates, CurrentUser currentUser) {
        this.learning = learning;
        this.certificates = certificates;
        this.currentUser = currentUser;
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
