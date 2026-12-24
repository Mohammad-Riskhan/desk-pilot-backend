package com.riskhan.desk_pilot_b.user.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID tenantId;

    /** Unique within the company. Always lower case. */
    private String email;

    private String passwordHash;

    private String fullName;

    @Enumerated(EnumType.STRING)
    private Role role;

    /** Agents who are away get no new tickets automatically. */
    private boolean available = true;

    /** The categories an agent handles. Empty means all of them. */
    @ElementCollection
    @CollectionTable(name = "agent_categories", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "category_id")
    @BatchSize(size = 50)
    private Set<UUID> categoryIds = new HashSet<>();

    @CreationTimestamp
    private Instant createdAt;
}
