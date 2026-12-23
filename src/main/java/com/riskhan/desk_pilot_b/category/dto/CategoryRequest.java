package com.riskhan.desk_pilot_b.category.dto;

import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull Priority defaultPriority) {
}
