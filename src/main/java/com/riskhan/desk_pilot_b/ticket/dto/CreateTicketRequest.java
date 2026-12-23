package com.riskhan.desk_pilot_b.ticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** customerEmail is used only when staff create a ticket on behalf of a customer. */
public record CreateTicketRequest(
        @NotBlank @Size(max = 200) String subject,
        @NotBlank @Size(max = 10000) String description,
        @NotNull UUID categoryId,
        String customerEmail) {
}
