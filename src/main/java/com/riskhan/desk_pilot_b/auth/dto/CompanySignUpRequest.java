package com.riskhan.desk_pilot_b.auth.dto;

import com.riskhan.desk_pilot_b.user.dto.PasswordRule;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanySignUpRequest(
        @NotBlank @Size(max = 100) String companyName,
        @NotNull @Pattern(regexp = "[A-Za-z0-9]{2,20}", message = "must be 2-20 letters or digits") String companyCode,
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull @Pattern(regexp = PasswordRule.REGEX, message = PasswordRule.MESSAGE) String password) {
}
