package com.riskhan.desk_pilot_b.report.repository;

import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** What the reports need to know about one ticket. The agent and the rating can be null. */
public record TicketFact(
        TicketStatus status,
        Priority priority,
        UUID categoryId,
        String categoryName,
        UUID agentId,
        String agentName,
        Instant createdAt,
        Instant firstResponseDueAt,
        Instant firstRespondedAt,
        Instant resolutionDueAt,
        Instant resolvedAt,
        long pausedSeconds,
        Integer stars,
        Instant ratedAt,
        boolean unhappy) {

    public double firstResponseMinutes() {
        return minutes(Duration.between(createdAt, firstRespondedAt));
    }

    /** Without the time spent waiting on the customer. */
    public double resolutionMinutes() {
        return minutes(Duration.between(createdAt, resolvedAt).minusSeconds(pausedSeconds));
    }

    /** For resolved tickets. If staff never replied, resolving the ticket counts as the first response. */
    public boolean metSla() {
        Instant respondedAt = firstRespondedAt == null ? resolvedAt : firstRespondedAt;
        return !respondedAt.isAfter(firstResponseDueAt) && !resolvedAt.isAfter(resolutionDueAt);
    }

    private static double minutes(Duration duration) {
        return duration.toSeconds() / 60.0;
    }
}
