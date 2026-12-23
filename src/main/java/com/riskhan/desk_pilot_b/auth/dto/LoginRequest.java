package com.riskhan.desk_pilot_b.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank String companyCode,
        @NotBlank String email,
        @NotBlank String password) {
}
