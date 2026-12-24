package com.riskhan.desk_pilot_b.report.service;

import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.report.dto.ReportFilter;
import com.riskhan.desk_pilot_b.report.dto.ReportResponse;

public interface ReportService {

    /** Agents always get only their own numbers, whatever the filter says. */
    ReportResponse create(ReportFilter filter, CurrentUser user);
}
