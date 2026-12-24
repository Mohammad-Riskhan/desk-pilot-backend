package com.riskhan.desk_pilot_b.auth.service.impl;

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

    @Override
    @Transactional
    public AuthResponse signUpCompany(CompanySignUpRequest request) {
        Tenant tenant = tenantService.create(request.companyName(), request.companyCode());
        slaService.createDefaults(tenant.getId());
        User admin = userService.create(
                tenant.getId(), request.fullName(), request.email(), request.password(), Role.COMPANY_ADMIN);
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
        return toAuthResponse(customer, tenant);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        // The same error for every cause, so it doesn't reveal which part was wrong.
        Tenant tenant = tenantService.findByCode(request.companyCode())
                .orElseThrow(InvalidCredentialsException::new);
        User user = userService.findByCredentials(tenant.getId(), request.email(), request.password())
                .orElseThrow(InvalidCredentialsException::new);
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
