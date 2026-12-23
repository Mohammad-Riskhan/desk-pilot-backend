package com.riskhan.desk_pilot_b.message.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** internal is true for a note that the customer must not see. Leaving it out means a normal reply. */
public record MessageRequest(@NotBlank @Size(max = 10000) String body, Boolean internal) {

    public MessageRequest {
        internal = Boolean.TRUE.equals(internal);
    }
}
