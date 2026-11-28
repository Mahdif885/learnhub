package com.learnhub.api;

import com.learnhub.dto.account.ForgotPasswordRequest;
import com.learnhub.dto.account.ResetPasswordRequest;
import com.learnhub.dto.account.VerifyEmailRequest;
import com.learnhub.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.core.Context;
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
 * POST /api/auth/forgot-password  {email}            -> 204, whether the account exists or not
 * POST /api/auth/reset-password   {token, password}  -> 204
 * POST /api/auth/verify-email     {token}            -> 200 AuthResponse: creates the account of a sign-up (or confirms an
 *                                                       existing one) and signs its owner in
 * POST /api/auth/resend-verification {email}        -> 204, whether the account exists or not
 * </pre>
 * Login is limited: 5 failures on an account, or 20 from one address, within 15 minutes give 429 for 15 minutes.
 */
@Component
@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    private final AuthService authService;
    private final AccountService accounts;
    private final CurrentUser currentUser;

    public AuthResource(AuthService authService, AccountService accounts, CurrentUser currentUser) {
        this.authService = authService;
        this.accounts = accounts;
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
    public AuthResponse login(@Valid @NotNull LoginRequest request, @Context HttpServletRequest http) {
        return authService.login(request, clientAddress(http));
    }

    @POST
    @Path("/forgot-password")
    @PermitAll
    public Response forgotPassword(@Valid @NotNull ForgotPasswordRequest request) {
        accounts.forgotPassword(request.email());
        return Response.noContent().build();
    }

    @POST
    @Path("/reset-password")
    @PermitAll
    public Response resetPassword(@Valid @NotNull ResetPasswordRequest request) {
        accounts.resetPassword(request);
        return Response.noContent().build();
    }

    @POST
    @Path("/resend-verification")
    @PermitAll
    public Response resendVerification(@Valid @NotNull ForgotPasswordRequest request) {
        accounts.resendVerification(request.email());
        return Response.noContent().build();
    }

    @POST
    @Path("/verify-email")
    @PermitAll
    public AuthResponse verifyEmail(@Valid @NotNull VerifyEmailRequest request) {
        return accounts.verifyEmail(request.token());
    }

    /** The browser's address: set by the nginx proxy in front of the API, else the direct peer. */
    private static String clientAddress(HttpServletRequest http) {
        String real = http.getHeader("X-Real-IP");
        return real != null && !real.isBlank() ? real.strip() : http.getRemoteAddr();
    }

    @GET
    @Path("/me")
    public UserDto me() {
        return authService.profile(currentUser.id());
    }
}
