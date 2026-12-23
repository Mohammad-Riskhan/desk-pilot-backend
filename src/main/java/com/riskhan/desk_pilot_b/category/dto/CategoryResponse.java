package com.riskhan.desk_pilot_b.category.dto;

import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import java.util.UUID;

public record CategoryResponse(UUID id, String name, Priority defaultPriority) {
}
