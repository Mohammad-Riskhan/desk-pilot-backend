package com.riskhan.desk_pilot_b.ai.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record ReplyDraft(@JsonPropertyDescription("The reply to the customer, as plain text") String text) {
}
