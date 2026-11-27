package com.learnhub.dto.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Editable profile fields. The bio is shown on a trainer's public page. */
public record ProfileRequest(@NotBlank @Size(max = 80) String firstName, @NotBlank @Size(max = 80) String lastName,
                             @Size(max = 500) String bio) {
}
