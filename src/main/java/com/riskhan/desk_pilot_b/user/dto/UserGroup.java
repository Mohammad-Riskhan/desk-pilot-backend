package com.riskhan.desk_pilot_b.user.dto;

import com.riskhan.desk_pilot_b.user.entity.Role;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum UserGroup {
    STAFF(Set.of(Role.AGENT, Role.TEAM_LEADER, Role.COMPANY_ADMIN)),
    CUSTOMERS(Set.of(Role.CUSTOMER));

    private final Set<Role> roles;
}
