package com.riskhan.desk_pilot_b.ticket.dto;

import java.time.Instant;

/** The ticket's deadlines and when they were met. While paused, the deadlines will still move forward. */
public record SlaInfo(
        Instant firstResponseDueAt,
        Instant firstRespondedAt,
        Instant resolutionDueAt,
        Instant resolvedAt,
        boolean paused,
        boolean escalated) {
}
