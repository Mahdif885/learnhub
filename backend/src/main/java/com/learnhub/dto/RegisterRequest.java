package com.learnhub.dto;

import com.learnhub.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Self sign-up. Only FORMATEUR and APPRENANT can be chosen; admins are created by an admin. */
public record RegisterRequest(
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank
        @Size(min = 8, max = 100, message = "must be between 8 and 100 characters")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "must contain at least one letter and one digit")
        String password,
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        @NotNull Role role
) {}
