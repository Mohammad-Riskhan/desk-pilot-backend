package com.riskhan.desk_pilot_b.sla.controller;

import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.sla.dto.SlaTargetDto;
import com.riskhan.desk_pilot_b.sla.dto.SlaTargetsRequest;
import com.riskhan.desk_pilot_b.sla.service.SlaService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sla-targets")
@PreAuthorize("hasRole('COMPANY_ADMIN')")
@RequiredArgsConstructor
public class SlaTargetController {

    private final SlaService slaService;

    @GetMapping
    public List<SlaTargetDto> list(@AuthenticationPrincipal CurrentUser user) {
        return slaService.list(user.tenantId());
    }

    @PutMapping
    public List<SlaTargetDto> update(
            @Valid @RequestBody SlaTargetsRequest request, @AuthenticationPrincipal CurrentUser user) {
        return slaService.update(request.targets(), user.tenantId());
    }
}
