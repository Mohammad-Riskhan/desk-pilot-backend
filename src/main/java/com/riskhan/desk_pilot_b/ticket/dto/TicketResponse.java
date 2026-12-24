package com.riskhan.desk_pilot_b.ticket.dto;

import com.riskhan.desk_pilot_b.rating.dto.RatingDto;
import java.util.UUID;

/**
 * @param rating null until the customer has rated the ticket
 * @param suggestion null unless there is one that the user may accept
 */
public record TicketResponse(
        TicketListItem ticket,
        UUID assigneeId,
        TicketActions actions,
        RatingDto rating,
        TriageSuggestion suggestion) {
}
