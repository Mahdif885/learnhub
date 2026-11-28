package com.learnhub.dto.announcement;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param email also send it by e-mail to the enrolled learners */
public record AnnouncementRequest(@NotBlank @Size(max = 150) String title, @NotBlank @Size(max = 5000) String body,
                                  boolean email) {
}
