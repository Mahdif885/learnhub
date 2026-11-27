package com.learnhub.api;

import com.learnhub.dto.course.LessonDto;
import com.learnhub.dto.course.ProgressUpdateDto;
import com.learnhub.dto.course.ProgressUpdateRequest;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.LearningService;
import com.learnhub.service.ProgressService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

/**
 * <pre>
 * GET /api/lessons/{id}            open a lesson (enrolled learners, free previews, course editors)
 * PUT /api/lessons/{id}/progress   {positionSeconds, secondsSpent, completed} -> lesson and course progress
 * </pre>
 */
@Component
@Path("/lessons")
@Produces(MediaType.APPLICATION_JSON)
public class LessonResource {

    private final LearningService learning;
    private final ProgressService progress;
    private final CurrentUser currentUser;

    public LessonResource(LearningService learning, ProgressService progress, CurrentUser currentUser) {
        this.learning = learning;
        this.progress = progress;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/{id}")
    public LessonDto open(@PathParam("id") Long id) {
        return learning.openLesson(id, currentUser.get());
    }

    @PUT
    @Path("/{id}/progress")
    @Consumes(MediaType.APPLICATION_JSON)
    public ProgressUpdateDto updateProgress(@PathParam("id") Long id, @Valid @NotNull ProgressUpdateRequest request) {
        return progress.update(id, request, currentUser.get());
    }
}
