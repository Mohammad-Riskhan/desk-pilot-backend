package com.riskhan.desk_pilot_b.user.service;

import com.riskhan.desk_pilot_b.common.dto.PageResponse;
import com.riskhan.desk_pilot_b.user.dto.AgentOption;
import com.riskhan.desk_pilot_b.user.dto.CreateStaffRequest;
import com.riskhan.desk_pilot_b.user.dto.UpdateStaffRequest;
import com.riskhan.desk_pilot_b.user.dto.UserGroup;
import com.riskhan.desk_pilot_b.user.dto.UserListItem;
import com.riskhan.desk_pilot_b.user.entity.Role;
import com.riskhan.desk_pilot_b.user.entity.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserService {

    User create(UUID tenantId, String fullName, String email, String password, Role role);

    /** Returns the user only if the email exists in this company and the password is correct. */
    Optional<User> findByCredentials(UUID tenantId, String email, String password);

    User getById(UUID id, UUID tenantId);

    /** The email may be null, for example when a staff member left it empty. */
    User getCustomerByEmail(String email, UUID tenantId);

    User getAgent(UUID id, UUID tenantId);

    List<AgentOption> listAgents(UUID tenantId);

    PageResponse<UserListItem> list(UserGroup group, String search, int page, UUID tenantId);

    UserListItem createStaff(CreateStaffRequest request, UUID tenantId);

    /** Changes an agent or team leader. Admins and customers cannot be changed. */
    UserListItem updateStaff(UUID id, UpdateStaffRequest request, UUID tenantId);
}
