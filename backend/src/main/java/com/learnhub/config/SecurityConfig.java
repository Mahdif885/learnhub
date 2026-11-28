package com.learnhub.config;

import com.learnhub.security.AppUserDetailsService;
import com.learnhub.security.JwtAuthenticationFilter;
import com.learnhub.security.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Stateless JWT security.
 *
 * <p>URL rules here give coarse access control; fine-grained rules are declared on JAX-RS resources
 * with {@code @RolesAllowed} (enabled in {@link JerseyConfig}) and ownership checks in services.</p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
                                                   AppUserDetailsService userDetailsService) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // no cookies/sessions: tokens are sent explicitly
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(ant(HttpMethod.OPTIONS, "/**")).permitAll()
                        .requestMatchers(ant(null, "/api/auth/register"), ant(null, "/api/auth/login")).permitAll()
                        .requestMatchers(ant(HttpMethod.POST, "/api/auth/forgot-password"), ant(HttpMethod.POST, "/api/auth/reset-password"),
                                ant(HttpMethod.POST, "/api/auth/verify-email"),
                                ant(HttpMethod.POST, "/api/auth/resend-verification")).permitAll()
                        .requestMatchers(ant(null, "/api/health"), ant(null, "/actuator/health/**")).permitAll()
                        // Error page: a 403 from the rules below is forwarded here; requiring a token on the forward
                        // (which has none) would turn it into a 401
                        .requestMatchers(ant(null, "/error")).permitAll()
                        // Public catalog and certificate verification
                        .requestMatchers(ant(HttpMethod.GET, "/api/courses/**"), ant(HttpMethod.GET, "/api/categories/**")).permitAll()
                        .requestMatchers(ant(HttpMethod.GET, "/api/certificates/verify/**")).permitAll()
                        .requestMatchers(ant(HttpMethod.GET, "/api/public/**")).permitAll()
                        .requestMatchers(ant(null, "/api/live/play/**")).permitAll() // live quiz from a phone, no account
                        // Stripe calls the webhook without a token: its signature is checked instead
                        .requestMatchers(ant(HttpMethod.GET, "/api/payments/config"), ant(HttpMethod.POST, "/api/payments/webhook")).permitAll()
                        // Media content: course thumbnails are public; MediaAccessService checks every other file
                        .requestMatchers(ant(HttpMethod.GET, "/api/media/*/content")).permitAll()
                        // STOMP handshake: authentication happens on the CONNECT frame (StompAuthChannelInterceptor)
                        .requestMatchers(ant(null, "/ws/**")).permitAll()
                        .requestMatchers(ant(null, "/api/admin/**")).hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, userDetailsService),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * Explicit path matchers: the app runs two servlets (Jersey for /api, Spring MVC for /ws and /actuator),
     * so Spring Security needs matchers that do not depend on Spring MVC.
     */
    @SuppressWarnings("deprecation")
    private static RequestMatcher ant(HttpMethod method, String pattern) {
        // antMatcher(method, pattern) rejects a null method: use the single-argument form for "any method"
        return method == null
                ? AntPathRequestMatcher.antMatcher(pattern)
                : AntPathRequestMatcher.antMatcher(method, pattern);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(AppProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(properties.cors().allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Range"));
        config.setExposedHeaders(List.of("Content-Range", "Accept-Ranges", "Content-Length", "Content-Disposition"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
