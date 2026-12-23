package com.riskhan.desk_pilot_b.ticket.dto;

import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import jakarta.validation.constraints.NotNull;

public record PriorityRequest(@NotNull Priority priority) {
}
