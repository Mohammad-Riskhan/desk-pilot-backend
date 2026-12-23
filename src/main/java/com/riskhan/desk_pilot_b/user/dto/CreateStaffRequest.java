package com.riskhan.desk_pilot_b.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

/** categoryIds applies to agents only; an empty set means all categories. */
public record CreateStaffRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull @Pattern(regexp = PasswordRule.REGEX, message = PasswordRule.MESSAGE) String password,
        @NotNull StaffRole role,
        @NotNull Set<@NotNull UUID> categoryIds) {
}
