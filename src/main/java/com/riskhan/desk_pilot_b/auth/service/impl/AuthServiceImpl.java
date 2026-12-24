package com.riskhan.desk_pilot_b.auth.service.impl;

import com.riskhan.desk_pilot_b.audit.entity.AuditAction;
import com.riskhan.desk_pilot_b.audit.service.AuditService;
import com.riskhan.desk_pilot_b.auth.dto.AuthResponse;
import com.riskhan.desk_pilot_b.auth.dto.CompanySignUpRequest;
import com.riskhan.desk_pilot_b.auth.dto.LoginRequest;
import com.riskhan.desk_pilot_b.auth.dto.RegisterRequest;
import com.riskhan.desk_pilot_b.auth.service.AuthService;
import com.riskhan.desk_pilot_b.common.exception.InvalidCredentialsException;
import com.riskhan.desk_pilot_b.common.exception.ResourceNotFoundException;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.common.security.JwtService;
import com.riskhan.desk_pilot_b.sla.service.SlaService;
import com.riskhan.desk_pilot_b.tenant.entity.Tenant;
import com.riskhan.desk_pilot_b.tenant.service.TenantService;
import com.riskhan.desk_pilot_b.user.dto.UserResponse;
import com.riskhan.desk_pilot_b.user.entity.Role;
import com.riskhan.desk_pilot_b.user.entity.User;
import com.riskhan.desk_pilot_b.user.mapper.UserMapper;
import com.riskhan.desk_pilot_b.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    private final TenantService tenantService;
    private final SlaService slaService;
    private final UserService userService;
    private final UserMapper userMapper;
    private final JwtService jwtService;
    private final AuditService auditService;

    @Override
    @Transactional
    public AuthResponse signUpCompany(CompanySignUpRequest request) {
        Tenant tenant = tenantService.create(request.companyName(), request.companyCode());
        slaService.createDefaults(tenant.getId());
        User admin = userService.create(
                tenant.getId(), request.fullName(), request.email(), request.password(), Role.COMPANY_ADMIN);
        auditNewUser(admin);
        return toAuthResponse(admin, tenant);
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        Tenant tenant = tenantService.findByCode(request.companyCode())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "COMPANY_NOT_FOUND", "No company uses this company code"));
        User customer = userService.create(
                tenant.getId(), request.fullName(), request.email(), request.password(), Role.CUSTOMER);
        auditNewUser(customer);
        return toAuthResponse(customer, tenant);
    }

    /** Someone who created their own account. */
    private void auditNewUser(User user) {
        auditService.recordChange(
                user.getTenantId(),
                user.getId(),
                AuditAction.USER_CREATED,
                user.getFullName(),
                null,
                user.getRole().name());
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        // The same error for every cause, so it doesn't reveal which part was wrong.
        Tenant tenant = tenantService.findByCode(request.companyCode())
                .orElseThrow(InvalidCredentialsException::new);
        User user = userService.findByCredentials(tenant.getId(), request.email(), request.password())
                .orElseThrow(InvalidCredentialsException::new);
        auditService.record(tenant.getId(), user.getId(), AuditAction.LOGIN, user.getFullName());
        return toAuthResponse(user, tenant);
    }

    @Override
    public UserResponse getProfile(CurrentUser currentUser) {
        User user = userService.getById(currentUser.id(), currentUser.tenantId());
        return userMapper.toResponse(user, tenantService.getById(currentUser.tenantId()));
    }

    private AuthResponse toAuthResponse(User user, Tenant tenant) {
        JwtService.Token token = jwtService.createToken(user.getId(), user.getTenantId());
        return new AuthResponse(token.value(), token.expiresAt(), userMapper.toResponse(user, tenant));
    }
}
