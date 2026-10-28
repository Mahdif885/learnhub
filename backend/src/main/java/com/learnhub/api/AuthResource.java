package com.learnhub.api;

import com.learnhub.dto.AuthResponse;
import com.learnhub.dto.LoginRequest;
import com.learnhub.dto.RegisterRequest;
import com.learnhub.dto.UserDto;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.AuthService;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

/**
 * Authentication API.
 *
 * <pre>
 * POST /api/auth/register  {email, password, firstName, lastName, role}  -> 201 AuthResponse
 * POST /api/auth/login     {email, password}                             -> 200 AuthResponse
 * GET  /api/auth/me                                                       -> 200 UserDto
 * </pre>
 */
@Component
@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    private final AuthService authService;
    private final CurrentUser currentUser;

    public AuthResource(AuthService authService, CurrentUser currentUser) {
        this.authService = authService;
        this.currentUser = currentUser;
    }

    @POST
    @Path("/register")
    @PermitAll
    public Response register(@Valid @NotNull RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    @POST
    @Path("/login")
    @PermitAll
    public AuthResponse login(@Valid @NotNull LoginRequest request) {
        return authService.login(request);
    }

    @GET
    @Path("/me")
    public UserDto me() {
        return authService.profile(currentUser.id());
    }
}
