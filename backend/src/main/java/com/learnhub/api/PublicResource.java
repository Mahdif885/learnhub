package com.learnhub.api;

import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Role;
import com.learnhub.dto.PublicStatsDto;
import com.learnhub.repository.CertificateRepository;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.UserRepository;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

/**
 * Public endpoints for visitors without an account.
 * <pre>
 * GET /api/public/stats   {publishedCourses, learners, trainers, certificates}
 * </pre>
 */
@Component
@Path("/public")
@Produces(MediaType.APPLICATION_JSON)
public class PublicResource {

    private final CourseRepository courses;
    private final UserRepository users;
    private final CertificateRepository certificates;

    public PublicResource(CourseRepository courses, UserRepository users, CertificateRepository certificates) {
        this.courses = courses;
        this.users = users;
        this.certificates = certificates;
    }

    @GET
    @Path("/stats")
    public PublicStatsDto stats() {
        return new PublicStatsDto(courses.countByStatus(CourseStatus.PUBLISHED), users.countByRole(Role.APPRENANT),
                users.countByRole(Role.FORMATEUR), certificates.count());
    }
}
