package com.riskhan.desk_pilot_b.notification.mapper;

import com.riskhan.desk_pilot_b.notification.dto.NotificationList;
import com.riskhan.desk_pilot_b.notification.entity.Notification;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public NotificationList.Item toItem(Notification notification, String companyCode) {
        Ticket ticket = notification.getTicket();
        return new NotificationList.Item(
                notification.getId(),
                notification.getType(),
                ticket.getId(),
                ticket.key(companyCode),
                ticket.getSubject(),
                notification.getReadAt() != null,
                notification.getCreatedAt());
    }
}
