package com.riskhan.desk_pilot_b.common.exception;

import org.springframework.http.HttpStatus;

/** There is no API key, or the Claude API did not give a usable answer. */
public class AiUnavailableException extends ApiException {

    public AiUnavailableException() {
        super(HttpStatus.SERVICE_UNAVAILABLE, "AI_UNAVAILABLE", "The AI could not help this time");
    }
}
