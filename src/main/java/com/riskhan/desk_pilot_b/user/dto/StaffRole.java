package com.riskhan.desk_pilot_b.user.dto;

import com.riskhan.desk_pilot_b.user.entity.Role;

/** The roles an admin can give to staff. */
public enum StaffRole {
    AGENT,
    TEAM_LEADER;

    public Role toRole() {
        return Role.valueOf(name());
    }
}
