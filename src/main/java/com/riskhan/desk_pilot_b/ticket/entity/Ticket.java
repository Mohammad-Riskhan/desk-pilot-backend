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
import java.time.Instant;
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

    public void touch() {
        updatedAt = Instant.now();
    }

    public boolean isAssignedTo(UUID userId) {
        return assignee != null && assignee.getId().equals(userId);
    }
}
