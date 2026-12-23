package com.riskhan.desk_pilot_b.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Base for errors that are reported to the client with a specific status and code. */
@Getter
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    protected ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
