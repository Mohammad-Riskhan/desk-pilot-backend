package com.riskhan.desk_pilot_b.notification.service.impl;

import com.riskhan.desk_pilot_b.common.realtime.RealtimePublisher;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.notification.dto.NotificationList;
import com.riskhan.desk_pilot_b.notification.entity.Notification;
import com.riskhan.desk_pilot_b.notification.entity.NotificationType;
import com.riskhan.desk_pilot_b.notification.mapper.NotificationMapper;
import com.riskhan.desk_pilot_b.notification.repository.NotificationRepository;
import com.riskhan.desk_pilot_b.notification.service.NotificationService;
import com.riskhan.desk_pilot_b.tenant.service.TenantService;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import com.riskhan.desk_pilot_b.user.entity.User;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final TenantService tenantService;
    private final RealtimePublisher realtime;

    @Override
    @Transactional
    public void add(User recipient, NotificationType type, Ticket ticket) {
        Notification notification = new Notification();
        notification.setTenantId(ticket.getTenantId());
        notification.setUserId(recipient.getId());
        notification.setTicket(ticket);
        notification.setType(type);
        notificationRepository.save(notification);
        realtime.notificationAdded(recipient.getId(), ticket.getId());
    }

    @Override
    public NotificationList latest(CurrentUser user) {
        String companyCode = tenantService.getById(user.tenantId()).getCode();
        return new NotificationList(
                notificationRepository.countByUserIdAndTenantIdAndReadAtIsNull(user.id(), user.tenantId()),
                notificationRepository
                        .findTop20ByUserIdAndTenantIdOrderByCreatedAtDesc(user.id(), user.tenantId()).stream()
                        .map(notification -> notificationMapper.toItem(notification, companyCode))
                        .toList());
    }

    @Override
    @Transactional
    public void markRead(UUID ticketIdOrNull, CurrentUser user) {
        if (ticketIdOrNull == null) {
            notificationRepository.markAllRead(user.id(), user.tenantId(), Instant.now());
        } else {
            notificationRepository.markTicketRead(user.id(), user.tenantId(), ticketIdOrNull, Instant.now());
        }
    }
}
