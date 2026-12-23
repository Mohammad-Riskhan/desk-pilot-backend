package com.riskhan.desk_pilot_b.auth.dto;

import com.riskhan.desk_pilot_b.user.dto.UserResponse;
import java.time.Instant;

public record AuthResponse(String token, Instant expiresAt, UserResponse user) {
}
