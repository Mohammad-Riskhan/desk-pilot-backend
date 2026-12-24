package com.riskhan.desk_pilot_b.user.dto;

import java.util.UUID;

/** An agent that a ticket can be assigned to. */
public record AgentOption(UUID id, String fullName, boolean available) {
}
