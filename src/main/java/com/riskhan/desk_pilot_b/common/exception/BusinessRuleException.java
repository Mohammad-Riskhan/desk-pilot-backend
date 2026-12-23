package com.riskhan.desk_pilot_b.common.exception;

import org.springframework.http.HttpStatus;

/** The request is valid but conflicts with a rule or with existing data. */
public class BusinessRuleException extends ApiException {

    public BusinessRuleException(String code, String message) {
        super(HttpStatus.CONFLICT, code, message);
    }
}
