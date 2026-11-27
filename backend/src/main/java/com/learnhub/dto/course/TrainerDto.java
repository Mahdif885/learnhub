package com.learnhub.dto.course;

import com.learnhub.domain.User;

/** Public information about a course author. */
public record TrainerDto(Long id, String firstName, String lastName, String bio) {

    public static TrainerDto from(User user) {
        return new TrainerDto(user.getId(), user.getFirstName(), user.getLastName(), user.getBio());
    }
}
