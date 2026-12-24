package com.riskhan.desk_pilot_b.user.service;

import com.riskhan.desk_pilot_b.common.dto.PageResponse;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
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

    /** The agent who should get a new ticket of this category (FR-10). Empty if nobody is available. */
    Optional<User> findAgentForNewTicket(UUID tenantId, UUID categoryId);

    /** The team leaders or, in a company without any, the admin. */
    List<User> getEscalationContacts(UUID tenantId);

    void setAvailable(UUID id, boolean available, UUID tenantId);

    PageResponse<UserListItem> list(UserGroup group, String search, int page, UUID tenantId);

    UserListItem createStaff(CreateStaffRequest request, CurrentUser admin);

    /** Changes an agent or team leader. Admins and customers cannot be changed. */
    UserListItem updateStaff(UUID id, UpdateStaffRequest request, CurrentUser admin);
}
