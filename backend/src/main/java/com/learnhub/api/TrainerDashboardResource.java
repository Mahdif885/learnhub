package com.learnhub.api;

import com.learnhub.dto.dashboard.TrainerDashboardDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.DashboardService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

/** GET /api/trainer/dashboard: statistics of my courses (all courses for an admin). */
@Component
@Path("/trainer/dashboard")
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed({"FORMATEUR", "ADMIN"})
public class TrainerDashboardResource {

    private final DashboardService dashboards;
    private final CurrentUser currentUser;

    public TrainerDashboardResource(DashboardService dashboards, CurrentUser currentUser) {
        this.dashboards = dashboards;
        this.currentUser = currentUser;
    }

    @GET
    public TrainerDashboardDto dashboard() {
        return dashboards.trainer(currentUser.get());
    }
}
