package com.riskhan.desk_pilot_b.sla.dto;

import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Minutes, from 1 minute to 30 days. */
public record SlaTargetDto(
        @NotNull Priority priority,
        @Min(1) @Max(43200) int firstResponseMinutes,
        @Min(1) @Max(43200) int resolutionMinutes) {
}
