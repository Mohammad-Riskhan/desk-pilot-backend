package com.riskhan.desk_pilot_b.notification.service;

import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.notification.dto.NotificationList;
import com.riskhan.desk_pilot_b.notification.entity.NotificationType;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import com.riskhan.desk_pilot_b.user.entity.User;
import java.util.UUID;

public interface NotificationService {

    /** Saves an in-app notification and tells the user's open browsers. */
    void add(User recipient, NotificationType type, Ticket ticket);

    NotificationList latest(CurrentUser user);

    /** Marks the user's notifications as read: all of them, or only those of one ticket. */
    void markRead(UUID ticketIdOrNull, CurrentUser user);
}
