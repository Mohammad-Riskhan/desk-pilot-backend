package com.riskhan.desk_pilot_b.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import com.riskhan.desk_pilot_b.ai.dto.TriageAnswer;
import com.riskhan.desk_pilot_b.ai.service.AiClient;
import com.riskhan.desk_pilot_b.ai.service.impl.ClaudeClient;
import com.riskhan.desk_pilot_b.common.exception.AiUnavailableException;
import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Uses a small local server instead of the real Claude API. */
class ClaudeClientTests {

    private final List<String> requests = new ArrayList<>();
    private final Set<Integer> connections = new HashSet<>();
    private HttpServer server;
    private int status = 200;
    private String stopReason = "end_turn";
    private String answer = "{\\\"category\\\":\\\"Repairs\\\",\\\"priority\\\":\\\"HIGH\\\",\\\"unhappy\\\":true}";
    private long delayMillis;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/v1/messages", exchange -> {
            requests.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            connections.add(exchange.getRemoteAddress().getPort());
            try {
                Thread.sleep(delayMillis);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            byte[] body = """
                    {"id":"msg_1","type":"message","role":"assistant","model":"claude-opus-5-6",
                     "content":[{"type":"text","text":"%s"}],"stop_reason":"%s","stop_sequence":null,
                     "usage":{"input_tokens":1,"output_tokens":1}}
                    """.formatted(answer, stopReason).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void readsTheAnswer() {
        assertThat(ask("key")).isEqualTo(new TriageAnswer("Repairs", Priority.HIGH, true));
        assertThat(requests.get(0))
                .contains("\"claude-opus-5-6\"", "\"effort\":\"low\"", "json_schema", "\"URGENT\"", "The question");
    }

    @Test
    void everyCallOpensANewConnection() {
        AiClient client = client("key");
        client.ask("Instructions", "One", TriageAnswer.class);
        client.ask("Instructions", "Two", TriageAnswer.class);
        assertThat(connections).hasSize(2);
    }

    @Test
    void failuresAreNotRetried() {
        status = 529;
        assertUnavailable("key");
        assertThat(requests).hasSize(1);
    }

    @Test
    void refusalsAndBrokenAnswersAreNotUsed() {
        stopReason = "refusal";
        assertUnavailable("key");
        stopReason = "end_turn";
        answer = "not json";
        assertUnavailable("key");
    }

    @Test
    void slowCallsAreStopped() {
        delayMillis = 1500;
        assertUnavailable("key");
    }

    @Test
    void nothingIsSentWithoutAKey() {
        assertUnavailable(" ");
        assertThat(requests).isEmpty();
    }

    private void assertUnavailable(String apiKey) {
        assertThatThrownBy(() -> ask(apiKey)).isInstanceOf(AiUnavailableException.class);
    }

    private TriageAnswer ask(String apiKey) {
        return client(apiKey).ask("Instructions", "The question", TriageAnswer.class);
    }

    private AiClient client(String apiKey) {
        String url = "http://localhost:" + server.getAddress().getPort();
        return new ClaudeClient(apiKey, url, "claude-opus-5-6", Duration.ofSeconds(1));
    }
}
