package com.riskhan.desk_pilot_b.user.mapper;

import com.riskhan.desk_pilot_b.tenant.entity.Tenant;
import com.riskhan.desk_pilot_b.user.dto.UserListItem;
import com.riskhan.desk_pilot_b.user.dto.UserResponse;
import com.riskhan.desk_pilot_b.user.entity.User;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    /** Call inside a transaction, because the categories are loaded lazily. */
    public UserListItem toListItem(User user) {
        return new UserListItem(
                user.getId(), user.getFullName(), user.getEmail(), user.getRole(), Set.copyOf(user.getCategoryIds()));
    }

    public UserResponse toResponse(User user, Tenant tenant) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isAvailable(),
                user.getTenantId(),
                tenant.getCode(),
                tenant.getName());
    }
}
