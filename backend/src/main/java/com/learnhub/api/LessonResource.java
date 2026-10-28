package com.learnhub.api;

import com.learnhub.dto.course.LessonDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.LearningService;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

/** GET /api/lessons/{id}: open a lesson (enrolled learners, free previews, course editors). */
@Component
@Path("/lessons")
@Produces(MediaType.APPLICATION_JSON)
public class LessonResource {

    private final LearningService learning;
    private final CurrentUser currentUser;

    public LessonResource(LearningService learning, CurrentUser currentUser) {
        this.learning = learning;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/{id}")
    public LessonDto open(@PathParam("id") Long id) {
        return learning.openLesson(id, currentUser.get());
    }
}
