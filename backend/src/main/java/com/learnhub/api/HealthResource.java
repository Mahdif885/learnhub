package com.learnhub.api;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;

/** Simple liveness endpoint of the JAX-RS API: GET /api/health. */
@Component
@Path("/health")
@Produces(MediaType.APPLICATION_JSON)
public class HealthResource {

    @GET
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", "learnhub-api", "time", Instant.now().toString());
    }
}
