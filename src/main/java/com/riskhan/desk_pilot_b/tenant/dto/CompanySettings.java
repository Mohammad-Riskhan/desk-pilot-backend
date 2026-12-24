package com.riskhan.desk_pilot_b.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** @param aiEnabled false turns off all AI features for this company */
public record CompanySettings(@NotBlank @Size(max = 100) String companyName, @NotNull Boolean aiEnabled) {
}
