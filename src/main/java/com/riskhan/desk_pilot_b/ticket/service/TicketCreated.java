package com.riskhan.desk_pilot_b.ticket.service;

import java.util.UUID;

/** Published when a new ticket is saved. */
public record TicketCreated(UUID tenantId, UUID ticketId, String subject, String description) {
}
