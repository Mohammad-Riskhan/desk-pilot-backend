package com.riskhan.desk_pilot_b.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

/** categoryIds applies to agents only; an empty set means all categories. */
public record UpdateStaffRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotNull StaffRole role,
        @NotNull Set<@NotNull UUID> categoryIds) {
}
