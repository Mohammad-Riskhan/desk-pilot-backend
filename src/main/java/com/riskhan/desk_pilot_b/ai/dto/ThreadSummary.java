package com.riskhan.desk_pilot_b.ai.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record ThreadSummary(
        @JsonPropertyDescription("What the customer needs, in one or two sentences")
        String problem,
        @JsonPropertyDescription("What staff and the customer have done so far, in one to three sentences")
        String stepsTaken,
        @JsonPropertyDescription("What staff should do next, in one sentence")
        String nextStep) {
}
