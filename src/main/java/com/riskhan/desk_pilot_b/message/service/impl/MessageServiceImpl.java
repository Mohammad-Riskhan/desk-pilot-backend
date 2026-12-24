package com.riskhan.desk_pilot_b.message.service.impl;

import com.riskhan.desk_pilot_b.attachment.service.AttachmentService;
import com.riskhan.desk_pilot_b.audit.service.AuditService;
import com.riskhan.desk_pilot_b.common.realtime.RealtimePublisher;
import com.riskhan.desk_pilot_b.common.realtime.Topics;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.message.dto.MessageRequest;
import com.riskhan.desk_pilot_b.message.dto.MessageResponse;
import com.riskhan.desk_pilot_b.message.entity.EventType;
import com.riskhan.desk_pilot_b.message.entity.Message;
import com.riskhan.desk_pilot_b.message.entity.MessageType;
import com.riskhan.desk_pilot_b.message.mapper.MessageMapper;
import com.riskhan.desk_pilot_b.message.repository.MessageRepository;
import com.riskhan.desk_pilot_b.message.service.MessageService;
import com.riskhan.desk_pilot_b.notification.entity.NotificationType;
import com.riskhan.desk_pilot_b.notification.service.NotificationService;
import com.riskhan.desk_pilot_b.tenant.service.TenantService;
import com.riskhan.desk_pilot_b.ticket.dto.TicketActions;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import com.riskhan.desk_pilot_b.ticket.service.TicketAccess;
import com.riskhan.desk_pilot_b.user.entity.Role;
import com.riskhan.desk_pilot_b.user.entity.User;
import com.riskhan.desk_pilot_b.user.service.UserService;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MessageServiceImpl implements MessageService {

    private final MessageRepository messageRepository;
    private final MessageMapper messageMapper;
    private final AttachmentService attachmentService;
    private final TicketAccess ticketAccess;
    private final UserService userService;
    private final NotificationService notificationService;
    private final RealtimePublisher realtime;
    private final AuditService auditService;
    private final TenantService tenantService;

    @Override
    public List<MessageResponse> list(UUID ticketId, CurrentUser user) {
        ticketAccess.getVisible(ticketId, user);
        boolean customer = user.role() == Role.CUSTOMER;
        Set<MessageType> types = customer
                ? EnumSet.of(MessageType.PUBLIC, MessageType.EVENT)
                : EnumSet.allOf(MessageType.class);
        return messageRepository
                .findByTicketIdAndTenantIdAndTypeInOrderBySeq(ticketId, user.tenantId(), types).stream()
                .filter(message -> !customer || message.getEventType() != EventType.ESCALATED)
                .map(messageMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public MessageResponse add(UUID ticketId, MessageRequest request, List<MultipartFile> files, CurrentUser user) {
        Ticket ticket = ticketAccess.getForUpdate(ticketId, user);
        TicketActions actions = ticketAccess.actions(ticket, user);
        if (request.internal() ? !actions.note() : !actions.reply()) {
            throw new AccessDeniedException("Not allowed for this ticket");
        }
        User author = userService.getById(user.id(), user.tenantId());
        MessageType type = request.internal() ? MessageType.NOTE : MessageType.PUBLIC;
        Message message = save(ticket, author, type, request.body(), files);
        if (type == MessageType.PUBLIC) {
            ticket.touch();
            if (author.getRole() != Role.CUSTOMER) {
                ticket.markFirstResponse();
                notificationService.add(ticket.getCustomer(), NotificationType.REPLY, ticket);
            } else if (ticket.getAssignee() != null) {
                notificationService.add(ticket.getAssignee(), NotificationType.REPLY, ticket);
            }
            if (replyStartsWork(ticket, author)) {
                TicketStatus before = ticket.getStatus();
                ticket.moveTo(TicketStatus.IN_PROGRESS);
                addEvent(ticket, author, EventType.STATUS_CHANGED, before.name(), ticket.getStatus().name());
            }
        }
        return messageMapper.toResponse(message);
    }

    @Override
    @Transactional
    public void addDescription(Ticket ticket, User author, String description, List<MultipartFile> files) {
        save(ticket, author, MessageType.PUBLIC, description, files);
    }

    @Override
    @Transactional
    public void addEvent(Ticket ticket, User actor, EventType type, String before, String after) {
        Message event = newMessage(ticket, actor, MessageType.EVENT);
        event.setEventType(type);
        event.setEventValue(after);
        messageRepository.save(event);
        publishChange(ticket, type != EventType.ESCALATED);
        auditService.recordChange(
                ticket.getTenantId(),
                actor == null ? null : actor.getId(),
                type.getAuditAction(),
                ticket.key(tenantService.getById(ticket.getTenantId()).getCode()),
                before,
                after);
    }

    private static boolean replyStartsWork(Ticket ticket, User author) {
        return switch (ticket.getStatus()) {
            case OPEN -> author.getRole() != Role.CUSTOMER;
            case WAITING_ON_CUSTOMER, RESOLVED -> author.getRole() == Role.CUSTOMER;
            case NEW, IN_PROGRESS, CLOSED -> false;
        };
    }

    private Message save(Ticket ticket, User author, MessageType type, String body, List<MultipartFile> files) {
        Message message = newMessage(ticket, author, type);
        message.setBody(body.trim());
        messageRepository.save(message);
        attachmentService.store(message, files);
        publishChange(ticket, type != MessageType.NOTE);
        return message;
    }

    /** Every change to a ticket adds to its thread, so this is the one place that announces changes. */
    private void publishChange(Ticket ticket, boolean customerSeesIt) {
        realtime.ticketChanged(Topics.staff(ticket.getTenantId()), ticket.getId());
        if (customerSeesIt) {
            realtime.ticketChanged(Topics.user(ticket.getCustomer().getId()), ticket.getId());
        }
    }

    private static Message newMessage(Ticket ticket, User author, MessageType type) {
        Message message = new Message();
        message.setTenantId(ticket.getTenantId());
        message.setTicket(ticket);
        message.setAuthor(author);
        message.setType(type);
        return message;
    }
}
