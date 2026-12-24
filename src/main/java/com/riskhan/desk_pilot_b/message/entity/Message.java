package com.riskhan.desk_pilot_b.message.entity;

import com.riskhan.desk_pilot_b.attachment.entity.Attachment;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import com.riskhan.desk_pilot_b.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

/** One entry in a ticket's thread. Events have an event type and value; other messages have a body. */
@Entity
@Table(name = "messages")
@Getter
@Setter
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Set by the database. Keeps the thread in order. */
    @Column(insertable = false, updatable = false)
    private Long seq;

    private UUID tenantId;

    @ManyToOne(fetch = FetchType.LAZY)
    private Ticket ticket;

    /** Null for events that the system triggered. */
    @ManyToOne(fetch = FetchType.LAZY)
    private User author;

    @Enumerated(EnumType.STRING)
    private MessageType type;

    private String body;

    @Enumerated(EnumType.STRING)
    private EventType eventType;

    private String eventValue;

    @OneToMany(mappedBy = "message")
    @OrderBy("fileName")
    @BatchSize(size = 50)
    private List<Attachment> attachments = new ArrayList<>();

    private Instant createdAt = Instant.now();
}
