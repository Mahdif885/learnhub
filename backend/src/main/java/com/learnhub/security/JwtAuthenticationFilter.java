package com.learnhub.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Reads the "Authorization: Bearer ..." header and authenticates the request.
 *
 * <p>Media streaming URLs (used directly in {@code <video src>} and {@code <a href>}, which cannot send
 * headers) may pass the token as an {@code access_token} query parameter instead.</p>
 *
 * <p>Not annotated with @Component on purpose: it is added to the security chain only,
 * otherwise Spring Boot would also register it as a global servlet filter.</p>
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";
    private static final String MEDIA_PATH_PREFIX = "/api/media/";

    private final JwtService jwtService;
    private final AppUserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, AppUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = extractToken(request);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            jwtService.claims(token).ifPresent(claims -> authenticate(claims, request));
        }
        chain.doFilter(request, response);
    }

    private void authenticate(Claims claims, HttpServletRequest request) {
        if (claims.getSubject() == null) {
            return;
        }
        try {
            AppUserPrincipal principal = userDetailsService.loadUserByUsername(claims.getSubject());
            // Disabled account, or token issued before the last password change
            if (!principal.isEnabled() || jwtService.isStale(claims, principal)) {
                return;
            }
            var authentication = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (UsernameNotFoundException ignored) {
            // Token refers to a deleted account: treat the request as anonymous.
        }
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER)) {
            return header.substring(BEARER.length());
        }
        if (request.getRequestURI().startsWith(MEDIA_PATH_PREFIX)) {
            return request.getParameter("access_token");
        }
        return null;
    }
}
