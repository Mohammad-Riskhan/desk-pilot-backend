package com.riskhan.desk_pilot_b.ticket.dto;

import java.util.UUID;

public record TicketResponse(TicketListItem ticket, UUID assigneeId, TicketActions actions) {
}
