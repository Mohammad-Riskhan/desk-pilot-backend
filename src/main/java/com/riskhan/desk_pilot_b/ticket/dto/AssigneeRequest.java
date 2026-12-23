package com.riskhan.desk_pilot_b.ticket.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssigneeRequest(@NotNull UUID agentId) {
}
