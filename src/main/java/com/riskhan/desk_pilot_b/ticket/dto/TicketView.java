package com.riskhan.desk_pilot_b.ticket.dto;

/** The lists that staff can open. Agents only ever see their own and unassigned tickets. */
public enum TicketView {
    MINE,
    UNASSIGNED,
    OPEN,
    ESCALATED,
    FINISHED
}
