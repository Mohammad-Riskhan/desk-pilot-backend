package com.riskhan.desk_pilot_b.user.controller;

import com.riskhan.desk_pilot_b.common.dto.PageResponse;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.user.dto.AgentOption;
import com.riskhan.desk_pilot_b.user.dto.AvailabilityRequest;
import com.riskhan.desk_pilot_b.user.dto.CreateStaffRequest;
import com.riskhan.desk_pilot_b.user.dto.UpdateStaffRequest;
import com.riskhan.desk_pilot_b.user.dto.UserGroup;
import com.riskhan.desk_pilot_b.user.dto.UserListItem;
import com.riskhan.desk_pilot_b.user.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('COMPANY_ADMIN')")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public PageResponse<UserListItem> list(
            @RequestParam UserGroup group,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @AuthenticationPrincipal CurrentUser user) {
        return userService.list(group, search, page, user.tenantId());
    }

    /** For the "assign to" choice on a ticket, so team leaders can use it too. */
    @GetMapping("/agents")
    @PreAuthorize("hasAnyRole('TEAM_LEADER', 'COMPANY_ADMIN')")
    public List<AgentOption> listAgents(@AuthenticationPrincipal CurrentUser user) {
        return userService.listAgents(user.tenantId());
    }

    /** Agents switch themselves between available and away (FR-11). */
    @PutMapping("/me/availability")
    @PreAuthorize("hasRole('AGENT')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setAvailable(
            @Valid @RequestBody AvailabilityRequest request, @AuthenticationPrincipal CurrentUser user) {
        userService.setAvailable(user.id(), request.available(), user.tenantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserListItem createStaff(
            @Valid @RequestBody CreateStaffRequest request, @AuthenticationPrincipal CurrentUser user) {
        return userService.createStaff(request, user.tenantId());
    }

    @PutMapping("/{id}")
    public UserListItem updateStaff(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStaffRequest request,
            @AuthenticationPrincipal CurrentUser user) {
        return userService.updateStaff(id, request, user.tenantId());
    }
}
