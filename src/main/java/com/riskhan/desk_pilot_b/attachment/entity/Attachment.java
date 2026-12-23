package com.riskhan.desk_pilot_b.attachment.entity;

import com.riskhan.desk_pilot_b.message.entity.Message;
import jakarta.persistence.Entity;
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
import org.hibernate.annotations.CreationTimestamp;

/** A file of a message. Its content is saved as uploads/{tenantId}/{id}. */
@Entity
@Table(name = "attachments")
@Getter
@Setter
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID tenantId;

    @ManyToOne(fetch = FetchType.LAZY)
    private Message message;

    private String fileName;

    private long sizeBytes;

    @CreationTimestamp
    private Instant createdAt;
}
