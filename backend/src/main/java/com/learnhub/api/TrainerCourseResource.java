package com.learnhub.api;

import com.learnhub.dto.course.CourseDetailDto;
import com.learnhub.dto.course.CourseOutlineDto;
import com.learnhub.dto.course.CourseOutlineRequest;
import com.learnhub.dto.course.CourseReadinessDto;
import com.learnhub.service.CourseOutlineService;
import com.learnhub.dto.course.CourseRequest;
import com.learnhub.dto.course.CourseSummaryDto;
import com.learnhub.dto.course.ModuleDto;
import com.learnhub.dto.course.ModuleRequest;
import com.learnhub.dto.course.ReorderRequest;
import com.learnhub.dto.dashboard.CourseFunnelDto;
import com.learnhub.dto.dashboard.CourseLearnerDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.CourseAuthoringService;
import com.learnhub.service.CourseFunnelService;
import com.learnhub.service.DashboardService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Course authoring for trainers (and admins). Ownership is checked in the service.
 *
 * <pre>
 * GET    /api/trainer/courses                   my courses (admin: all)
 * POST   /api/trainer/courses                   create (draft)            -> 201
 * POST   /api/trainer/courses/outline           AI: plan of a course from a topic (not saved)
 * POST   /api/trainer/courses/from-outline      create a draft from a reviewed plan -> 201
 * GET    /api/trainer/courses/{id}              course with outline, drafts included
 * PUT    /api/trainer/courses/{id}              update general information
 * DELETE /api/trainer/courses/{id}              delete (409 if learners are enrolled)
 * GET    /api/trainer/courses/{id}/readiness    "Prêt à publier ?": 9 points, 2 of them required
 * POST   /api/trainer/courses/{id}/publish      make visible in the catalog (400 while a required point is missing)
 * POST   /api/trainer/courses/{id}/unpublish    back to draft
 * POST   /api/trainer/courses/{id}/modules      add a module               -> 201
 * PUT    /api/trainer/courses/{id}/modules/order  {ids: [...]}
 * GET    /api/trainer/courses/{id}/learners  learners with their progress
 * </pre>
 */
@Component
@Path("/trainer/courses")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed({"FORMATEUR", "ADMIN"})
public class TrainerCourseResource {

    private final CourseAuthoringService authoring;
    private final DashboardService dashboards;
    private final CourseFunnelService funnels;
    private final CourseOutlineService outlines;
    private final CurrentUser currentUser;

    public TrainerCourseResource(CourseAuthoringService authoring, DashboardService dashboards, CourseFunnelService funnels,
                                 CourseOutlineService outlines, CurrentUser currentUser) {
        this.outlines = outlines;
        this.authoring = authoring;
        this.dashboards = dashboards;
        this.funnels = funnels;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/{id}/learners")
    public List<CourseLearnerDto> learners(@PathParam("id") Long id) {
        return dashboards.courseLearners(id, currentUser.get());
    }

    /** Drop-off statistics: lesson by lesson, how many learners reached, finished and stopped. */
    @GET
    @Path("/{id}/funnel")
    public CourseFunnelDto funnel(@PathParam("id") Long id) {
        return funnels.funnel(id, currentUser.get());
    }

    @GET
    public List<CourseSummaryDto> mine() {
        return authoring.myCourses(currentUser.get());
    }

    @POST
    public Response create(@Valid @NotNull CourseRequest request) {
        return Response.status(Response.Status.CREATED).entity(authoring.create(request, currentUser.get())).build();
    }

    /** "Créer un cours avec l'IA", step 1: the model proposes a plan. The local model can take a minute or two. */
    @POST
    @Path("/outline")
    public CourseOutlineDto outline(@Valid @NotNull CourseOutlineRequest request) {
        return outlines.outline(request, currentUser.get());
    }

    /** Step 2: the plan, as reviewed by the trainer, becomes a draft course. */
    @POST
    @Path("/from-outline")
    public Response fromOutline(@Valid @NotNull CourseOutlineDto outline) {
        return Response.status(Response.Status.CREATED).entity(authoring.createFromOutline(outline, currentUser.get())).build();
    }

    @GET
    @Path("/{id}")
    public CourseDetailDto get(@PathParam("id") Long id) {
        return authoring.forEditor(id, currentUser.get());
    }

    @PUT
    @Path("/{id}")
    public CourseDetailDto update(@PathParam("id") Long id, @Valid @NotNull CourseRequest request) {
        return authoring.update(id, request, currentUser.get());
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        authoring.delete(id, currentUser.get());
        return Response.noContent().build();
    }

    @GET
    @Path("/{id}/readiness")
    public CourseReadinessDto readiness(@PathParam("id") Long id) {
        return authoring.readiness(id, currentUser.get());
    }

    @POST
    @Path("/{id}/publish")
    public CourseDetailDto publish(@PathParam("id") Long id) {
        return authoring.publish(id, currentUser.get());
    }

    @POST
    @Path("/{id}/unpublish")
    public CourseDetailDto unpublish(@PathParam("id") Long id) {
        return authoring.unpublish(id, currentUser.get());
    }

    @POST
    @Path("/{id}/modules")
    public Response addModule(@PathParam("id") Long id, @Valid @NotNull ModuleRequest request) {
        ModuleDto module = authoring.addModule(id, request, currentUser.get());
        return Response.status(Response.Status.CREATED).entity(module).build();
    }

    @PUT
    @Path("/{id}/modules/order")
    public List<ModuleDto> reorderModules(@PathParam("id") Long id, @Valid @NotNull ReorderRequest request) {
        return authoring.reorderModules(id, request.ids(), currentUser.get());
    }
}
