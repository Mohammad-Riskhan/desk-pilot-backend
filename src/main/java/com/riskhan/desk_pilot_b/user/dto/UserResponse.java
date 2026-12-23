package com.riskhan.desk_pilot_b.user.dto;

import com.riskhan.desk_pilot_b.user.entity.Role;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String fullName,
        String email,
        Role role,
        String companyCode,
        String companyName) {
}
