package com.riskhan.desk_pilot_b.sla.service;

import com.riskhan.desk_pilot_b.message.entity.EventType;
import com.riskhan.desk_pilot_b.message.service.MessageService;
import com.riskhan.desk_pilot_b.notification.entity.NotificationType;
import com.riskhan.desk_pilot_b.notification.service.NotificationService;
import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import com.riskhan.desk_pilot_b.ticket.repository.TicketRepository;
import com.riskhan.desk_pilot_b.user.entity.User;
import com.riskhan.desk_pilot_b.user.service.UserService;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Warns about and escalates one ticket (FR-16, FR-17). */
@Service
@RequiredArgsConstructor
public class SlaChecker {

    private final TicketRepository ticketRepository;
    private final MessageService messageService;
    private final NotificationService notificationService;
    private final UserService userService;

    @Transactional
    public void check(UUID ticketId, Instant now) {
        Ticket ticket = ticketRepository.findForSlaCheck(ticketId).orElseThrow();
        if (!ticket.isTimerRunning()) {
            return; // it changed after the job found it
        }
        Instant dueAt = ticket.nextDeadline();
        if (!now.isBefore(dueAt)) {
            if (ticket.getEscalatedAt() == null) {
                escalate(ticket, now);
            }
        } else if (ticket.getSlaWarnedAt() == null && ticket.getAssignee() != null && !now.isBefore(warnAt(ticket))) {
            ticket.setSlaWarnedAt(now);
            notificationService.add(ticket.getAssignee(), NotificationType.SLA_WARNING, ticket);
        }
    }

    /** The moment when 80% of the target is used. */
    private static Instant warnAt(Ticket ticket) {
        Instant dueAt = ticket.nextDeadline();
        Duration target = Duration.between(ticket.getCreatedAt(), dueAt).minusSeconds(ticket.getPausedSeconds());
        return dueAt.minus(target.dividedBy(5));
    }

    /** The deadlines stay the same: a shorter target for the higher priority would be missed at once. */
    private void escalate(Ticket ticket, Instant now) {
        ticket.setEscalatedAt(now);
        Priority before = ticket.getPriority();
        ticket.setPriority(oneLevelUp(before));
        messageService.addEvent(ticket, null, EventType.ESCALATED, before.name(), ticket.getPriority().name());

        Set<User> recipients = new LinkedHashSet<>(userService.getEscalationContacts(ticket.getTenantId()));
        if (ticket.getAssignee() != null) {
            recipients.add(ticket.getAssignee());
        }
        recipients.forEach(user -> notificationService.add(user, NotificationType.ESCALATED, ticket));
    }

    private static Priority oneLevelUp(Priority priority) {
        Priority[] all = Priority.values();
        return all[Math.min(priority.ordinal() + 1, all.length - 1)];
    }
}
