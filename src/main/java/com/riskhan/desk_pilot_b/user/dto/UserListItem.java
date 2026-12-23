package com.riskhan.desk_pilot_b.user.dto;

import com.riskhan.desk_pilot_b.user.entity.Role;
import java.util.Set;
import java.util.UUID;

/** A user as the company admin sees it. */
public record UserListItem(UUID id, String fullName, String email, Role role, Set<UUID> categoryIds) {
}
