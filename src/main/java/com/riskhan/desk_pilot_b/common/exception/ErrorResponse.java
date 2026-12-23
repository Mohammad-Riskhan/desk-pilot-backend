package com.riskhan.desk_pilot_b.common.exception;

import java.time.Instant;
import java.util.List;

/** The one error format used by every endpoint (SPEC section 8). */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String message,
        List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {
    }

    public static ErrorResponse of(int status, String code, String message) {
        return new ErrorResponse(Instant.now(), status, code, message, List.of());
    }
}
