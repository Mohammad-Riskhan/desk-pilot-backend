package com.riskhan.desk_pilot_b.ai.service;

import com.riskhan.desk_pilot_b.common.exception.AiUnavailableException;

/** The one way to reach the AI, so tests can replace it. */
public interface AiClient {

    /**
     * Asks one question and waits for the answer. Don't call it inside a transaction, because it can take a while.
     *
     * @param answerType a record that describes the answer
     * @throws AiUnavailableException if there is no usable answer
     */
    <T> T ask(String instructions, String input, Class<T> answerType);
}
