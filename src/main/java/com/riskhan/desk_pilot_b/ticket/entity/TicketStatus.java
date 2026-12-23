package com.riskhan.desk_pilot_b.ticket.entity;

import java.util.Set;

public enum TicketStatus {
    NEW,
    OPEN,
    IN_PROGRESS,
    WAITING_ON_CUSTOMER,
    RESOLVED,
    CLOSED;

    /** Tickets that nobody has to work on any more. */
    public static final Set<TicketStatus> FINISHED = Set.of(RESOLVED, CLOSED);
}
