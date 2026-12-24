package com.riskhan.desk_pilot_b.ai.service.impl;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.MessageCreateParams;
import com.anthropic.models.beta.messages.StructuredMessageCreateParams;
import com.riskhan.desk_pilot_b.ai.service.AiClient;
import com.riskhan.desk_pilot_b.common.exception.AiUnavailableException;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Calls the Claude API. A failed call is logged and not retried. */
@Slf4j
@Component
public class ClaudeClient implements AiClient {

    private final String model;

    /** Null without an API key. */
    private final AnthropicClient client;

    public ClaudeClient(
            @Value("${app.ai.api-key}") String apiKey,
            @Value("${app.ai.base-url}") String baseUrl,
            @Value("${app.ai.model}") String model,
            @Value("${app.ai.timeout}") Duration timeout) {
        this.model = model;
        this.client = apiKey.isBlank() ? null : AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .timeout(timeout)
                .maxRetries(0)
                // A new connection for every call: an idle one may be closed already, which would fail the call
                .maxIdleConnections(0)
                .keepAliveDuration(Duration.ofSeconds(1))
                .build();
        if (client == null) {
            log.info("CLAUDE_API_KEY is not set, so the AI features are unavailable");
        }
    }

    @Override
    public <T> T ask(String instructions, String input, Class<T> answerType) {
        if (client == null) {
            throw new AiUnavailableException();
        }
        StructuredMessageCreateParams<T> request = MessageCreateParams.builder()
                .model(model)
                .maxTokens(8000L)
                // If the model declines a request, another Claude model answers it
                .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
                .fallbacksDefault()
                .system(instructions)
                .addUserMessage(input)
                .outputConfig(answerType, BetaOutputConfig.Effort.LOW)
                .build();
        try {
            var response = client.beta().messages().create(request);
            BetaStopReason stop = response.stopReason().orElse(null);
            if (!BetaStopReason.END_TURN.equals(stop)) {
                throw new IllegalStateException("no usable answer: " + stop);
            }
            return response.content().stream()
                    .flatMap(block -> block.text().stream())
                    .reduce((earlier, last) -> last) // the last text block holds the answer
                    .orElseThrow()
                    .text();
        } catch (RuntimeException ex) {
            // Any failure means the same for the user: no help from the AI this time
            log.warn("Claude API call for {} failed: {}", answerType.getSimpleName(), ex.toString());
            throw new AiUnavailableException();
        }
    }
}
