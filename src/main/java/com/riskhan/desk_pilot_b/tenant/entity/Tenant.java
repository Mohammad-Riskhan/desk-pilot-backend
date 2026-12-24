package com.riskhan.desk_pilot_b.tenant.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

/** A company that uses DeskPilot. */
@Entity
@Table(name = "tenants")
@Getter
@Setter
public class Tenant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String name;

    /** Short unique code that users type at login. Always lower case. */
    private String code;

    /** Admins can turn all AI features off. */
    private boolean aiEnabled = true;

    @CreationTimestamp
    private Instant createdAt;
}
