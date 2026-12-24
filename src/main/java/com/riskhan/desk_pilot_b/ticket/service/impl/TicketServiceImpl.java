package com.riskhan.desk_pilot_b.ticket.service.impl;

import com.riskhan.desk_pilot_b.category.entity.Category;
import com.riskhan.desk_pilot_b.category.service.CategoryService;
import com.riskhan.desk_pilot_b.common.dto.PageResponse;
import com.riskhan.desk_pilot_b.common.exception.BusinessRuleException;
import com.riskhan.desk_pilot_b.common.realtime.RealtimePublisher;
import com.riskhan.desk_pilot_b.common.realtime.Topics;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.message.entity.EventType;
import com.riskhan.desk_pilot_b.message.service.MessageService;
import com.riskhan.desk_pilot_b.notification.entity.NotificationType;
import com.riskhan.desk_pilot_b.notification.service.NotificationService;
import com.riskhan.desk_pilot_b.rating.dto.RatingDto;
import com.riskhan.desk_pilot_b.rating.service.RatingService;
import com.riskhan.desk_pilot_b.sla.service.SlaService;
import com.riskhan.desk_pilot_b.tenant.service.TenantService;
import com.riskhan.desk_pilot_b.ticket.dto.CreateTicketRequest;
import com.riskhan.desk_pilot_b.ticket.dto.TicketListItem;
import com.riskhan.desk_pilot_b.ticket.dto.TicketResponse;
import com.riskhan.desk_pilot_b.ticket.dto.TicketView;
import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import com.riskhan.desk_pilot_b.ticket.mapper.TicketMapper;
import com.riskhan.desk_pilot_b.ticket.repository.TicketRepository;
import com.riskhan.desk_pilot_b.ticket.repository.TicketSpecs;
import com.riskhan.desk_pilot_b.ticket.service.TicketAccess;
import com.riskhan.desk_pilot_b.ticket.service.TicketCreated;
import com.riskhan.desk_pilot_b.ticket.service.TicketService;
import com.riskhan.desk_pilot_b.user.entity.Role;
import com.riskhan.desk_pilot_b.user.entity.User;
import com.riskhan.desk_pilot_b.user.service.UserService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TicketServiceImpl implements TicketService {

    private static final int PAGE_SIZE = 20;
    private static final Sort LATEST_FIRST = Sort.by(Sort.Direction.DESC, "updatedAt", "number");

    private final TicketRepository ticketRepository;
    private final TicketAccess ticketAccess;
    private final TicketMapper ticketMapper;
    private final MessageService messageService;
    private final CategoryService categoryService;
    private final TenantService tenantService;
    private final UserService userService;
    private final SlaService slaService;
    private final NotificationService notificationService;
    private final RatingService ratingService;
    private final RealtimePublisher realtime;
    private final ApplicationEventPublisher events;

    @Override
    public PageResponse<TicketListItem> list(TicketView view, String search, int page, CurrentUser user) {
        Specification<Ticket> filter =
                TicketSpecs.inTenant(user.tenantId()).and(TicketSpecs.matching(search));
        Pageable pageable = PageRequest.of(page, PAGE_SIZE);

        if (user.role() == Role.CUSTOMER) {
            filter = filter.and(TicketSpecs.ofCustomer(user.id()));
            pageable = PageRequest.of(page, PAGE_SIZE, LATEST_FIRST);
        } else {
            boolean finished = view == TicketView.FINISHED;
            filter = filter.and(TicketSpecs.finished(finished));
            if (user.role() == Role.AGENT) {
                filter = filter.and(TicketSpecs.assignedTo(user.id()).or(TicketSpecs.unassigned()));
            }
            if (view == TicketView.MINE) {
                filter = filter.and(TicketSpecs.assignedTo(user.id()));
            } else if (view == TicketView.UNASSIGNED) {
                filter = filter.and(TicketSpecs.unassigned());
            } else if (view == TicketView.ESCALATED) {
                filter = filter.and(TicketSpecs.escalated());
            }
            if (finished) {
                pageable = PageRequest.of(page, PAGE_SIZE, LATEST_FIRST);
            } else {
                filter = filter.and(TicketSpecs.queueOrder());
            }
        }

        String companyCode = companyCode(user);
        return PageResponse.of(
                ticketRepository.findAll(filter, pageable), ticket ->
                        ticketMapper.toListItem(ticket, companyCode, user.role() != Role.CUSTOMER));
    }

    @Override
    public TicketResponse get(UUID id, CurrentUser user) {
        return toResponse(ticketAccess.getVisible(id, user), user);
    }

    @Override
    @Transactional
    public TicketResponse create(CreateTicketRequest request, List<MultipartFile> files, CurrentUser user) {
        Category category = categoryService.getById(request.categoryId(), user.tenantId());
        User author = userService.getById(user.id(), user.tenantId());

        Ticket ticket = new Ticket();
        ticket.setTenantId(user.tenantId());
        ticket.setSubject(request.subject().trim());
        ticket.setCategory(category);
        ticket.setPriority(category.getDefaultPriority());
        ticket.setCustomer(author.getRole() == Role.CUSTOMER
                ? author
                : userService.getCustomerByEmail(request.customerEmail(), user.tenantId()));
        slaService.setDeadlines(ticket);
        // Also makes simultaneous new tickets wait for each other, so auto-assignment counts correctly
        ticket.setNumber(tenantService.nextTicketNumber(user.tenantId()));
        ticketRepository.save(ticket);
        messageService.addDescription(ticket, author, request.description(), files);
        userService.findAgentForNewTicket(user.tenantId(), category.getId())
                .ifPresent(agent -> setAssignee(ticket, agent, null));
        events.publishEvent(new TicketCreated(
                user.tenantId(), ticket.getId(), ticket.getSubject(), request.description()));
        return toResponse(ticket, user);
    }

    @Override
    @Transactional
    public TicketResponse changeStatus(UUID id, TicketStatus status, CurrentUser user) {
        Ticket ticket = ticketAccess.getForUpdate(id, user);
        if (!ticketAccess.actions(ticket, user).statuses().contains(status)) {
            throw new BusinessRuleException(
                    "STATUS_NOT_ALLOWED", "The status cannot change from " + ticket.getStatus() + " to " + status);
        }
        moveTo(ticket, status, user);
        return toResponse(ticket, user);
    }

    @Override
    @Transactional
    public TicketResponse changePriority(UUID id, Priority priority, CurrentUser user) {
        Ticket ticket = ticketAccess.getForUpdate(id, user);
        requireAllowed(ticketAccess.actions(ticket, user).changePriority());
        setPriority(ticket, priority, user);
        return toResponse(ticket, user);
    }

    @Override
    @Transactional
    public TicketResponse take(UUID id, CurrentUser user) {
        Ticket ticket = ticketAccess.getForUpdate(id, user);
        requireAllowed(ticketAccess.actions(ticket, user).take());
        User agent = actor(user);
        setAssignee(ticket, agent, agent);
        return toResponse(ticket, user);
    }

    @Override
    @Transactional
    public TicketResponse assign(UUID id, UUID agentId, CurrentUser user) {
        Ticket ticket = ticketAccess.getForUpdate(id, user);
        requireAllowed(ticketAccess.actions(ticket, user).assign());
        if (!ticket.isAssignedTo(agentId)) {
            setAssignee(ticket, userService.getAgent(agentId, user.tenantId()), actor(user));
        }
        return toResponse(ticket, user);
    }

    @Override
    @Transactional
    public TicketResponse rate(UUID id, RatingDto rating, CurrentUser user) {
        Ticket ticket = ticketAccess.getForUpdate(id, user);
        requireAllowed(ticketAccess.actions(ticket, user).rate());
        ratingService.add(ticket, rating);
        moveTo(ticket, TicketStatus.CLOSED, user);
        return toResponse(ticket, user);
    }

    @Override
    @Transactional
    public void saveTriage(UUID id, UUID tenantId, UUID categoryId, Priority priority, boolean unhappy) {
        ticketRepository.findForUpdate(id, tenantId).ifPresent(ticket -> {
            ticket.setSuggestedCategory(categoryId == null ? null : categoryService.getById(categoryId, tenantId));
            ticket.setSuggestedPriority(priority);
            ticket.setUnhappy(unhappy);
            realtime.ticketChanged(Topics.staff(tenantId), id);
        });
    }

    @Override
    @Transactional
    public TicketResponse decideSuggestion(UUID id, boolean accept, CurrentUser user) {
        Ticket ticket = ticketAccess.getForUpdate(id, user);
        requireAllowed(ticketAccess.actions(ticket, user).changePriority());
        if (accept && ticket.getSuggestedCategory() != null) {
            setCategory(ticket, ticket.getSuggestedCategory(), user);
        }
        if (accept && ticket.getSuggestedPriority() != null) {
            setPriority(ticket, ticket.getSuggestedPriority(), user);
        }
        ticket.setSuggestedCategory(null);
        ticket.setSuggestedPriority(null);
        realtime.ticketChanged(Topics.staff(user.tenantId()), id);
        return toResponse(ticket, user);
    }

    private void setCategory(Ticket ticket, Category category, CurrentUser user) {
        Category before = ticket.getCategory();
        if (!before.getId().equals(category.getId())) {
            ticket.setCategory(category);
            ticket.touch();
            messageService.addEvent(
                    ticket, actor(user), EventType.CATEGORY_CHANGED, before.getName(), category.getName());
        }
    }

    private void setPriority(Ticket ticket, Priority priority, CurrentUser user) {
        Priority before = ticket.getPriority();
        if (before != priority) {
            ticket.setPriority(priority);
            slaService.setDeadlines(ticket);
            ticket.touch();
            messageService.addEvent(ticket, actor(user), EventType.PRIORITY_CHANGED, before.name(), priority.name());
        }
    }

    private void moveTo(Ticket ticket, TicketStatus status, CurrentUser user) {
        TicketStatus before = ticket.getStatus();
        ticket.moveTo(status);
        ticket.touch();
        messageService.addEvent(ticket, actor(user), EventType.STATUS_CHANGED, before.name(), status.name());
    }

    /** The actor is null when the system assigns the ticket. */
    private void setAssignee(Ticket ticket, User agent, User actor) {
        String before = ticket.getAssignee() == null ? null : ticket.getAssignee().getFullName();
        ticket.setAssignee(agent);
        if (ticket.getStatus() == TicketStatus.NEW) {
            ticket.moveTo(TicketStatus.OPEN);
        }
        ticket.touch();
        messageService.addEvent(ticket, actor, EventType.ASSIGNED, before, agent.getFullName());
        if (agent != actor) {
            notificationService.add(agent, NotificationType.ASSIGNED, ticket);
        }
    }

    private User actor(CurrentUser user) {
        return userService.getById(user.id(), user.tenantId());
    }

    private TicketResponse toResponse(Ticket ticket, CurrentUser user) {
        return ticketMapper.toResponse(
                ticket,
                companyCode(user),
                user.role() != Role.CUSTOMER,
                ticketAccess.actions(ticket, user),
                ratingService.find(ticket).orElse(null));
    }

    private String companyCode(CurrentUser user) {
        return tenantService.getById(user.tenantId()).getCode();
    }

    private static void requireAllowed(boolean allowed) {
        if (!allowed) {
            throw new AccessDeniedException("Not allowed for this ticket");
        }
    }
}
