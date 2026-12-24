package com.riskhan.desk_pilot_b.ticket.dto;

import com.riskhan.desk_pilot_b.ticket.entity.Priority;

/** What the AI would change. A value is null if the ticket already has it. */
public record TriageSuggestion(String categoryName, Priority priority) {
}
