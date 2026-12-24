package com.riskhan.desk_pilot_b.report.controller;

import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.report.dto.ReportFilter;
import com.riskhan.desk_pilot_b.report.dto.ReportResponse;
import com.riskhan.desk_pilot_b.report.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@PreAuthorize("hasAnyRole('AGENT', 'TEAM_LEADER', 'COMPANY_ADMIN')")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping
    public ReportResponse get(
            @Valid @ModelAttribute ReportFilter filter, @AuthenticationPrincipal CurrentUser user) {
        return reportService.create(filter, user);
    }
}
