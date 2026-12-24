package com.riskhan.desk_pilot_b.ticket.dto;

import com.riskhan.desk_pilot_b.rating.dto.RatingDto;
import java.util.UUID;

/** The rating is null until the customer has rated the ticket. */
public record TicketResponse(TicketListItem ticket, UUID assigneeId, TicketActions actions, RatingDto rating) {
}
