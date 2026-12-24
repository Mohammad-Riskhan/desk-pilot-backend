package com.riskhan.desk_pilot_b.ticket.dto;

import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import java.time.Instant;
import java.util.UUID;

/** assigneeName is null while the ticket is unassigned. For customers, sla is null and unhappy is
 * always false. */
public record TicketListItem(
        UUID id,
        String key,
        String subject,
        TicketStatus status,
        Priority priority,
        String categoryName,
        String customerName,
        String assigneeName,
        Instant createdAt,
        Instant updatedAt,
        SlaInfo sla,
        boolean unhappy) {
}
