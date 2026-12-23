package com.riskhan.desk_pilot_b.auth.service;

import com.riskhan.desk_pilot_b.auth.dto.AuthResponse;
import com.riskhan.desk_pilot_b.auth.dto.CompanySignUpRequest;
import com.riskhan.desk_pilot_b.auth.dto.LoginRequest;
import com.riskhan.desk_pilot_b.auth.dto.RegisterRequest;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.user.dto.UserResponse;

public interface AuthService {

    /** Creates a company and its first Company Admin. */
    AuthResponse signUpCompany(CompanySignUpRequest request);

    /** Registers a customer with an existing company. */
    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    UserResponse getProfile(CurrentUser currentUser);
}
