package com.riskhan.desk_pilot_b.category.entity;

import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "categories")
@Getter
@Setter
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID tenantId;

    /** Unique within the company, ignoring case. */
    private String name;

    @Enumerated(EnumType.STRING)
    private Priority defaultPriority;

    @CreationTimestamp
    private Instant createdAt;
}
