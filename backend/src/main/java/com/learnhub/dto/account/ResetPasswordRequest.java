package com.learnhub.dto.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The token from the e-mailed link and the new password (same rules as at sign-up). */
public record ResetPasswordRequest(
        @NotBlank @Size(max = 200) String token,
        @NotBlank
        @Size(min = 8, max = 100, message = "must be between 8 and 100 characters")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "must contain at least one letter and one digit")
        String password) {
}
