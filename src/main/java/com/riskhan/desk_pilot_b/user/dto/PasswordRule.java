package com.riskhan.desk_pilot_b.user.dto;

/** The rule for new passwords. Printable ASCII only, because BCrypt accepts at most 72 bytes. */
public final class PasswordRule {

    public static final String REGEX = "[ -~]{8,72}";
    public static final String MESSAGE = "must be 8-72 English letters, digits or symbols";

    private PasswordRule() {
    }
}
