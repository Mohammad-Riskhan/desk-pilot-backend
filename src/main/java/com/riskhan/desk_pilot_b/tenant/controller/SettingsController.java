package com.riskhan.desk_pilot_b.tenant.controller;

import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.tenant.dto.CompanySettings;
import com.riskhan.desk_pilot_b.tenant.service.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/settings")
@PreAuthorize("hasRole('COMPANY_ADMIN')")
@RequiredArgsConstructor
public class SettingsController {

    private final TenantService tenantService;

    @GetMapping
    public CompanySettings get(@AuthenticationPrincipal CurrentUser user) {
        return tenantService.getSettings(user.tenantId());
    }

    @PutMapping
    public CompanySettings update(
            @Valid @RequestBody CompanySettings settings, @AuthenticationPrincipal CurrentUser user) {
        return tenantService.updateSettings(settings, user);
    }
}
