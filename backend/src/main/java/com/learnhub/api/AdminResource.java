package com.learnhub.api;

import com.learnhub.dto.PageDto;
import com.learnhub.dto.course.CategoryDto;
import com.learnhub.dto.dashboard.AdminStatsDto;
import com.learnhub.dto.dashboard.AdminUserDto;
import com.learnhub.dto.dashboard.AdminUserUpdate;
import com.learnhub.dto.dashboard.CategoryRequest;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.AdminService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

/**
 * Administration (ADMIN role only).
 *
 * <pre>
 * GET    /api/admin/stats
 * GET    /api/admin/users?q=&amp;role=&amp;page=0&amp;size=20
 * PATCH  /api/admin/users/{id}        {role, enabled}
 * POST   /api/admin/categories        {name}  -> 201
 * PUT    /api/admin/categories/{id}   {name}
 * DELETE /api/admin/categories/{id}   (409 if courses use it)
 * </pre>
 */
@Component
@Path("/admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("ADMIN")
public class AdminResource {

    private final AdminService admin;
    private final CurrentUser currentUser;

    public AdminResource(AdminService admin, CurrentUser currentUser) {
        this.admin = admin;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/stats")
    public AdminStatsDto stats() {
        return admin.stats();
    }

    @GET
    @Path("/users")
    public PageDto<AdminUserDto> users(@QueryParam("q") String query, @QueryParam("role") String role,
                                       @QueryParam("page") @DefaultValue("0") int page,
                                       @QueryParam("size") @DefaultValue("20") int size) {
        return admin.users(query, role, page, size);
    }

    @PATCH
    @Path("/users/{id}")
    public AdminUserDto updateUser(@PathParam("id") Long id, @NotNull AdminUserUpdate update) {
        return admin.updateUser(id, update, currentUser.get());
    }

    @POST
    @Path("/categories")
    public Response createCategory(@Valid @NotNull CategoryRequest request) {
        return Response.status(Response.Status.CREATED).entity(admin.createCategory(request.name())).build();
    }

    @PUT
    @Path("/categories/{id}")
    public CategoryDto renameCategory(@PathParam("id") Long id, @Valid @NotNull CategoryRequest request) {
        return admin.renameCategory(id, request.name());
    }

    @DELETE
    @Path("/categories/{id}")
    public Response deleteCategory(@PathParam("id") Long id) {
        admin.deleteCategory(id);
        return Response.noContent().build();
    }
}
