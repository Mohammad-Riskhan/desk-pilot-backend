package com.riskhan.desk_pilot_b.ai.service;

import com.riskhan.desk_pilot_b.common.exception.AiUnavailableException;
import com.riskhan.desk_pilot_b.ticket.service.TicketCreated;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Runs after the ticket is saved and in the background, so creating a ticket never waits for the AI. */
@Component
@RequiredArgsConstructor
public class TriageListener {

    private final AiService aiService;

    @Async("aiExecutor")
    @TransactionalEventListener
    void onTicketCreated(TicketCreated ticket) {
        try {
            aiService.triage(ticket);
        } catch (AiUnavailableException ex) {
            // Already logged. The ticket just has no suggestion.
        }
    }
}
