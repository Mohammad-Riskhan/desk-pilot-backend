package com.riskhan.desk_pilot_b.notification.dto;

import com.riskhan.desk_pilot_b.notification.entity.NotificationType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The latest notifications, and how many are unread in total. */
public record NotificationList(long unreadCount, List<Item> items) {

    public record Item(
            UUID id, NotificationType type, UUID ticketId, String ticketKey, String subject, boolean read,
            Instant createdAt) {
    }
}
