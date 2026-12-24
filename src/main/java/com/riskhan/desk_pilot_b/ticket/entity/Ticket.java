package com.riskhan.desk_pilot_b.ticket.entity;

import com.riskhan.desk_pilot_b.category.entity.Category;
import com.riskhan.desk_pilot_b.user.entity.User;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "tickets")
@Getter
@Setter
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID tenantId;

    /** Counts up within the company. Shown with the company code, for example ACME-1042. */
    private int number;

    private String subject;

    @ManyToOne(fetch = FetchType.LAZY)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    private User customer;

    /** Null while the ticket waits in the queue. */
    @ManyToOne(fetch = FetchType.LAZY)
    private User assignee;

    @Enumerated(EnumType.STRING)
    private TicketStatus status = TicketStatus.NEW;

    @Enumerated(EnumType.STRING)
    private Priority priority;

    private Instant createdAt = Instant.now();

    /** The last change or public message. Internal notes don't count, because customers see this time. */
    private Instant updatedAt = Instant.now();

    private Instant firstResponseDueAt;

    private Instant resolutionDueAt;

    private Instant firstRespondedAt;

    private Instant resolvedAt;

    /** Set while the SLA timer is paused: waiting on the customer, or resolved. */
    private Instant pausedAt;

    /** The total of all finished pauses. The deadlines already include it. */
    private long pausedSeconds;

    private Instant slaWarnedAt;

    /** Set once, when the first deadline is missed. */
    private Instant escalatedAt;

    /** From the AI triage. Both are null when there is nothing to suggest, or after staff decided. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Category suggestedCategory;

    @Enumerated(EnumType.STRING)
    private Priority suggestedPriority;

    /** The AI found that the customer sounds angry. Only staff see it. */
    private boolean unhappy;

    /** The readable number, for example ACME-1042. */
    public String key(String companyCode) {
        return companyCode.toUpperCase(Locale.ROOT) + "-" + number;
    }

    /** Changes the status and pauses or continues the SLA timer (SPEC section 6). */
    public void moveTo(TicketStatus newStatus) {
        Instant now = Instant.now();
        boolean finished = TicketStatus.FINISHED.contains(newStatus);
        // Closing a resolved ticket changes nothing: the timer stopped when it was resolved
        if (!finished || resolvedAt == null) {
            endPause(now);
            pausedAt = finished || newStatus == TicketStatus.WAITING_ON_CUSTOMER ? now : null;
            resolvedAt = finished ? now : null;
        }
        status = newStatus;
    }

    /** Moves the deadlines that are still open forward by the paused time. */
    private void endPause(Instant now) {
        if (pausedAt == null) {
            return;
        }
        long seconds = Duration.between(pausedAt, now).toSeconds();
        pausedSeconds += seconds;
        if (firstRespondedAt == null) {
            firstResponseDueAt = firstResponseDueAt.plusSeconds(seconds);
        }
        resolutionDueAt = resolutionDueAt.plusSeconds(seconds);
        pausedAt = null;
    }

    public void setDeadlines(Duration firstResponse, Duration resolution) {
        if (firstRespondedAt == null) {
            firstResponseDueAt = createdAt.plus(firstResponse).plusSeconds(pausedSeconds);
        }
        resolutionDueAt = createdAt.plus(resolution).plusSeconds(pausedSeconds);
        slaWarnedAt = null;
    }

    public void markFirstResponse() {
        if (firstRespondedAt == null) {
            Instant now = Instant.now();
            if (pausedAt != null) {
                endPause(now);
                pausedAt = now; // still paused
            }
            firstRespondedAt = now;
            slaWarnedAt = null; // the resolution deadline gets its own warning
        }
    }

    public boolean isTimerRunning() {
        return pausedAt == null;
    }

    /** The first response deadline until staff reply, then the resolution deadline. */
    public Instant nextDeadline() {
        return firstRespondedAt == null ? firstResponseDueAt : resolutionDueAt;
    }

    public void touch() {
        updatedAt = Instant.now();
    }

    public boolean isAssignedTo(UUID userId) {
        return assignee != null && assignee.getId().equals(userId);
    }
}
