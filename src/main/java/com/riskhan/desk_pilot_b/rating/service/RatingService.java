package com.riskhan.desk_pilot_b.rating.service;

import com.riskhan.desk_pilot_b.rating.dto.RatingDto;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import java.util.Optional;

/** Stores ratings. TicketService decides whether a ticket can be rated. */
public interface RatingService {

    void add(Ticket ticket, RatingDto rating);

    Optional<RatingDto> find(Ticket ticket);
}
