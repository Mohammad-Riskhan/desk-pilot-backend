package com.riskhan.desk_pilot_b.message.dto;

import com.riskhan.desk_pilot_b.message.entity.EventType;
import com.riskhan.desk_pilot_b.message.entity.MessageType;
import com.riskhan.desk_pilot_b.user.entity.Role;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The author is null for events that the system triggered. */
public record MessageResponse(
        UUID id,
        MessageType type,
        UUID authorId,
        String authorName,
        Role authorRole,
        String body,
        EventType eventType,
        String eventValue,
        Instant createdAt,
        List<AttachmentInfo> attachments) {

    public record AttachmentInfo(UUID id, String fileName, long sizeBytes) {
    }
}
