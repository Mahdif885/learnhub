package com.learnhub.dto.qa;

import com.learnhub.domain.Course;
import com.learnhub.domain.Role;
import com.learnhub.domain.User;

/**
 * Who wrote a question or an answer.
 *
 * @param name  full name for the course trainer, otherwise first name and initial (never the e-mail)
 * @param badge {@code TRAINER} for the course trainer, {@code ADMIN} for an administrator, null for a learner
 */
public record AuthorDto(String name, String badge) {

    public static AuthorDto of(User user, Course course) {
        if (course.getTrainer().getId().equals(user.getId())) {
            return new AuthorDto(user.getFullName(), "TRAINER");
        }
        String last = user.getLastName();
        String name = user.getFirstName() + (last == null || last.isBlank() ? "" : " " + last.charAt(0) + ".");
        return new AuthorDto(name, user.getRole() == Role.ADMIN ? "ADMIN" : null);
    }
}
