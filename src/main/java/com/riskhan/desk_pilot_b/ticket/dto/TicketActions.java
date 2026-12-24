package com.riskhan.desk_pilot_b.ticket.dto;

import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import java.util.Set;

/** What the current user may do with a ticket right now, so the UI doesn't repeat the rules. */
public record TicketActions(
        boolean reply,
        boolean note,
        boolean take,
        boolean assign,
        boolean changePriority,
        boolean rate,
        boolean draftReply,
        boolean summarize,
        Set<TicketStatus> statuses) {
}
