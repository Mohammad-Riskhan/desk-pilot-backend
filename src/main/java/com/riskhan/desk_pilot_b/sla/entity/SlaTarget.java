package com.riskhan.desk_pilot_b.sla.entity;

import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** How fast tickets of one priority must be answered and resolved. */
@Entity
@Table(name = "sla_targets")
@Getter
@Setter
public class SlaTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID tenantId;

    @Enumerated(EnumType.STRING)
    private Priority priority;

    private int firstResponseMinutes;

    private int resolutionMinutes;
}
