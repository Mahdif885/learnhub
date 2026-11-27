package com.learnhub.api;

import com.learnhub.dto.trainer.TrainerProfileDto;
import com.learnhub.service.TrainerProfileService;
import jakarta.ws.rs.PathParam;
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
 * GET /api/public/stats           {publishedCourses, learners, trainers, certificates}
 * GET /api/public/trainers/{id}   a trainer's public page: bio, published courses, ratings, latest reviews
 * </pre>
 */
@Component
@Path("/public")
@Produces(MediaType.APPLICATION_JSON)
public class PublicResource {

    private final CourseRepository courses;
    private final UserRepository users;
    private final CertificateRepository certificates;
    private final TrainerProfileService trainers;

    public PublicResource(CourseRepository courses, UserRepository users, CertificateRepository certificates,
                          TrainerProfileService trainers) {
        this.trainers = trainers;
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

    @GET
    @Path("/trainers/{id}")
    public TrainerProfileDto trainer(@PathParam("id") Long id) {
        return trainers.profile(id);
    }
}
