package com.learnhub.api;

import com.learnhub.dto.review.ReviewDto;
import com.learnhub.dto.review.ReviewListDto;
import com.learnhub.dto.review.ReviewRequest;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.ReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

/**
 * Ratings and reviews of a course.
 * <pre>
 * GET    /api/courses/{courseId}/reviews        public: average, distribution, latest reviews; mine and canReview when signed in
 * PUT    /api/courses/{courseId}/reviews/mine   {rating 1-5, comment?}: write or change my review (learners who started the course)
 * DELETE /api/courses/{courseId}/reviews/mine   delete my review -> 204
 * </pre>
 */
@Component
@Path("/courses/{courseId}/reviews")
@Produces(MediaType.APPLICATION_JSON)
public class CourseReviewResource {

    private final ReviewService reviews;
    private final CurrentUser currentUser;

    public CourseReviewResource(ReviewService reviews, CurrentUser currentUser) {
        this.reviews = reviews;
        this.currentUser = currentUser;
    }

    @GET
    public ReviewListDto list(@PathParam("courseId") Long courseId) {
        return reviews.list(courseId, currentUser.optional().orElse(null));
    }

    @PUT
    @Path("/mine")
    @Consumes(MediaType.APPLICATION_JSON)
    public ReviewDto save(@PathParam("courseId") Long courseId, @Valid @NotNull ReviewRequest request) {
        return reviews.save(courseId, request, currentUser.get());
    }

    @DELETE
    @Path("/mine")
    public Response delete(@PathParam("courseId") Long courseId) {
        reviews.delete(courseId, currentUser.get());
        return Response.noContent().build();
    }
}
