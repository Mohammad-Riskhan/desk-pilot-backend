package com.riskhan.desk_pilot_b.ai.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.riskhan.desk_pilot_b.ticket.entity.Priority;

public record TriageAnswer(
        @JsonPropertyDescription("The best category, copied exactly from the list")
        String category,
        Priority priority,
        @JsonPropertyDescription("True if the customer sounds angry or very frustrated")
        boolean unhappy) {
}
