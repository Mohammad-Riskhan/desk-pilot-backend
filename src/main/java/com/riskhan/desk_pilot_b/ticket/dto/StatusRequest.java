package com.riskhan.desk_pilot_b.ticket.dto;

import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull TicketStatus status) {
}
