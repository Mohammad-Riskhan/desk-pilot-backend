package com.riskhan.desk_pilot_b.audit.entity;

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
import org.hibernate.annotations.Immutable;

/** One line of the audit log. Hibernate never updates it. */
@Entity
@Immutable
@Table(name = "audit_log")
@Getter
@Setter
public class AuditEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID tenantId;

    /** Null when the system did it. */
    @ManyToOne(fetch = FetchType.LAZY)
    private User actor;

    @Enumerated(EnumType.STRING)
    private AuditAction action;

    private String subject;

    private String beforeValue;

    private String afterValue;

    private Instant createdAt = Instant.now();
}
