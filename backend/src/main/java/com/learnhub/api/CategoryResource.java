package com.learnhub.api;

import com.learnhub.dto.course.CategoryDto;
import com.learnhub.service.CatalogService;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;

import java.util.List;

/** GET /api/categories (public): catalog filters. */
@Component
@Path("/categories")
@Produces(MediaType.APPLICATION_JSON)
public class CategoryResource {

    private final CatalogService catalog;

    public CategoryResource(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GET
    public List<CategoryDto> list() {
        return catalog.categories();
    }
}
