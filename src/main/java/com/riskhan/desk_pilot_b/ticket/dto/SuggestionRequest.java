package com.riskhan.desk_pilot_b.ticket.dto;

import jakarta.validation.constraints.NotNull;

/** Accepts or ignores the AI suggestion. */
public record SuggestionRequest(@NotNull Boolean accept) {
}
