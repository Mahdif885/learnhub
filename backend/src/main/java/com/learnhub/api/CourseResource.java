package com.learnhub.api;

import com.learnhub.dto.PageDto;
import com.learnhub.dto.course.CourseDetailDto;
import com.learnhub.dto.course.CourseSummaryDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.CatalogService;
import com.learnhub.service.LearningService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Public catalog and enrollment.
 *
 * <pre>
 * GET  /api/courses?q=&amp;category=&amp;level=&amp;page=0&amp;size=12  -> PageDto&lt;CourseSummaryDto&gt;  (public)
 * GET  /api/courses/{slug}                                -> CourseDetailDto            (public; drafts for editors)
 * GET  /api/courses/{slug}/related                        -> up to 3 similar published courses (public)
 * POST /api/courses/{id}/enroll                           -> 201 EnrollmentDto, 200 if already enrolled (learners)
 * </pre>
 * Course editing lives under /api/trainer (see {@link TrainerCourseResource}).
 */
@Component
@Path("/courses")
@Produces(MediaType.APPLICATION_JSON)
public class CourseResource {

    private final CatalogService catalog;
    private final LearningService learning;
    private final CurrentUser currentUser;

    public CourseResource(CatalogService catalog, LearningService learning, CurrentUser currentUser) {
        this.catalog = catalog;
        this.learning = learning;
        this.currentUser = currentUser;
    }

    @GET
    public PageDto<CourseSummaryDto> search(@QueryParam("q") String query,
                                            @QueryParam("category") String category,
                                            @QueryParam("level") String level,
                                            @QueryParam("price") String price,
                                            @QueryParam("sort") String sort,
                                            @QueryParam("page") @DefaultValue("0") int page,
                                            @QueryParam("size") @DefaultValue("12") int size) {
        return catalog.search(query, category, level, price, sort, page, size);
    }

    @GET
    @Path("/{slug}")
    public CourseDetailDto bySlug(@PathParam("slug") String slug) {
        return catalog.bySlug(slug, currentUser.optional().orElse(null));
    }

    @GET
    @Path("/{slug}/related")
    public List<CourseSummaryDto> related(@PathParam("slug") String slug) {
        return catalog.related(slug, 3);
    }

    @POST
    @Path("/{id}/enroll")
    @RolesAllowed("APPRENANT")
    public Response enroll(@PathParam("id") Long id) {
        LearningService.EnrollResult result = learning.enroll(id, currentUser.get());
        return Response.status(result.created() ? Response.Status.CREATED : Response.Status.OK)
                .entity(result.enrollment())
                .build();
    }
}
