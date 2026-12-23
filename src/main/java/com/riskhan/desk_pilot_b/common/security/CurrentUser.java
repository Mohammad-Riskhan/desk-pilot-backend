package com.riskhan.desk_pilot_b.common.security;

import com.riskhan.desk_pilot_b.user.entity.Role;
import java.util.UUID;

/** The logged-in user: ids from the JWT, role from the database. Services must take the tenant from here, never from the request. */
public record CurrentUser(UUID id, UUID tenantId, Role role) {
}
