package com.learnhub.dto.course;

import com.learnhub.domain.Category;

public record CategoryDto(Long id, String name, String slug) {

    public static CategoryDto from(Category category) {
        return category == null ? null : new CategoryDto(category.getId(), category.getName(), category.getSlug());
    }
}
