package com.learnhub.api;

import com.learnhub.dto.course.EnrollmentDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.LearningService;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

import java.util.List;

/** Data of the signed-in user. GET /api/me/enrollments: my courses, most recently opened first. */
@Component
@Path("/me")
@Produces(MediaType.APPLICATION_JSON)
public class MeResource {

    private final LearningService learning;
    private final CurrentUser currentUser;

    public MeResource(LearningService learning, CurrentUser currentUser) {
        this.learning = learning;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/enrollments")
    public List<EnrollmentDto> enrollments() {
        return learning.myEnrollments(currentUser.get());
    }
}
