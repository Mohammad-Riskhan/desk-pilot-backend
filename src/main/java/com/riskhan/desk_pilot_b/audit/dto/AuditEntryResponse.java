package com.riskhan.desk_pilot_b.audit.dto;

import com.riskhan.desk_pilot_b.audit.entity.AuditAction;
import java.time.Instant;
import java.util.UUID;

/** The actor's name is null when the system did it. AuditAction explains the other values. */
public record AuditEntryResponse(
        UUID id,
        AuditAction action,
        String actorName,
        String subject,
        String before,
        String after,
        Instant createdAt) {
}
