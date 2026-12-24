package com.riskhan.desk_pilot_b.ticket.repository;

import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.data.jpa.domain.Specification;

/** Filters for ticket lists. */
public final class TicketSpecs {

    /** A ticket number, alone or with the company code: 1042 or ACME-1042. */
    private static final Pattern NUMBER = Pattern.compile("(?:[a-z0-9]+-)?(\\d{1,9})");

    private TicketSpecs() {
    }

    public static Specification<Ticket> inTenant(UUID tenantId) {
        return (ticket, query, cb) -> cb.equal(ticket.get("tenantId"), tenantId);
    }

    public static Specification<Ticket> ofCustomer(UUID customerId) {
        return (ticket, query, cb) -> cb.equal(ticket.get("customer").get("id"), customerId);
    }

    public static Specification<Ticket> assignedTo(UUID agentId) {
        return (ticket, query, cb) -> cb.equal(ticket.get("assignee").get("id"), agentId);
    }

    public static Specification<Ticket> unassigned() {
        return (ticket, query, cb) -> cb.isNull(ticket.get("assignee"));
    }

    public static Specification<Ticket> finished(boolean finished) {
        return (ticket, query, cb) -> {
            var isFinished = ticket.get("status").in(TicketStatus.FINISHED);
            return finished ? isFinished : cb.not(isFinished);
        };
    }

    public static Specification<Ticket> escalated() {
        return (ticket, query, cb) -> cb.isNotNull(ticket.get("escalatedAt"));
    }

    /** Matches part of the subject or the whole ticket number. An empty text matches every ticket. */
    public static Specification<Ticket> matching(String search) {
        String text = search.trim().toLowerCase(Locale.ROOT);
        return (ticket, query, cb) -> {
            var inSubject = cb.gt(cb.locate(cb.lower(ticket.get("subject")), text), 0);
            Matcher number = NUMBER.matcher(text);
            return number.matches()
                    ? cb.or(inSubject, cb.equal(ticket.get("number"), Integer.valueOf(number.group(1))))
                    : inSubject;
        };
    }

    /** Most urgent first, then the least time left before the next SLA deadline (FR-14). */
    public static Specification<Ticket> queueOrder() {
        return (ticket, query, cb) -> {
            // The same filters are used to count tickets, and a count cannot be sorted
            if (query.getResultType() == Ticket.class) {
                var rank = cb.<Priority, Integer>selectCase(ticket.get("priority"))
                        .when(Priority.URGENT, 0)
                        .when(Priority.HIGH, 1)
                        .when(Priority.MEDIUM, 2)
                        .otherwise(3);
                var deadline = cb.<Instant>selectCase()
                        .when(cb.isNull(ticket.get("firstRespondedAt")), ticket.<Instant>get("firstResponseDueAt"))
                        .otherwise(ticket.<Instant>get("resolutionDueAt"));
                query.orderBy(cb.asc(rank), cb.asc(deadline), cb.asc(ticket.get("number")));
            }
            return cb.conjunction();
        };
    }
}
