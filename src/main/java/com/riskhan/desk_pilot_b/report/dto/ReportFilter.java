package com.riskhan.desk_pilot_b.report.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

/** Both dates are included, and days start at midnight in the given time zone. */
public record ReportFilter(
        @NotNull LocalDate from,
        @NotNull LocalDate to,
        @NotNull ZoneId zone,
        UUID categoryId,
        UUID agentId) {
}
