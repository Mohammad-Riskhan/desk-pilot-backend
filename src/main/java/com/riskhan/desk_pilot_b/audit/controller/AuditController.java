package com.riskhan.desk_pilot_b.audit.controller;

import com.riskhan.desk_pilot_b.audit.dto.AuditEntryResponse;
import com.riskhan.desk_pilot_b.audit.entity.AuditAction;
import com.riskhan.desk_pilot_b.audit.service.AuditService;
import com.riskhan.desk_pilot_b.common.dto.PageResponse;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit")
@PreAuthorize("hasAnyRole('TEAM_LEADER', 'COMPANY_ADMIN')")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping
    public PageResponse<AuditEntryResponse> search(
            @RequestParam(required = false) AuditAction action,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @AuthenticationPrincipal CurrentUser user) {
        return auditService.search(action, search, page, user.tenantId());
    }
}
