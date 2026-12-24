package com.riskhan.desk_pilot_b.sla.service;

import com.riskhan.desk_pilot_b.ticket.repository.TicketRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Checks the deadlines of every company's tickets (FR-18). The only code that reads across companies. */
@Slf4j
@Component
@RequiredArgsConstructor
public class SlaJob {

    private final TicketRepository ticketRepository;
    private final SlaChecker slaChecker;

    @Scheduled(fixedDelayString = "${app.sla.check-interval}", initialDelayString = "${app.sla.check-interval}")
    void run() {
        Instant now = Instant.now();
        for (UUID ticketId : ticketRepository.findIdsWithRunningTimer()) {
            try {
                slaChecker.check(ticketId, now);
            } catch (RuntimeException ex) {
                log.error("SLA check failed for ticket {}", ticketId, ex); // continue with the other tickets
            }
        }
    }
}
