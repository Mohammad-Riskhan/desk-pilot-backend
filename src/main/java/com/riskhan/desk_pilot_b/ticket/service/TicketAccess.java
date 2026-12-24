package com.riskhan.desk_pilot_b.ticket.service;

import static com.riskhan.desk_pilot_b.ticket.entity.TicketStatus.CLOSED;
import static com.riskhan.desk_pilot_b.ticket.entity.TicketStatus.IN_PROGRESS;
import static com.riskhan.desk_pilot_b.ticket.entity.TicketStatus.RESOLVED;
import static com.riskhan.desk_pilot_b.ticket.entity.TicketStatus.WAITING_ON_CUSTOMER;

import com.riskhan.desk_pilot_b.common.exception.ResourceNotFoundException;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.tenant.service.TenantService;
import com.riskhan.desk_pilot_b.ticket.dto.TicketActions;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import com.riskhan.desk_pilot_b.ticket.repository.TicketRepository;
import com.riskhan.desk_pilot_b.user.entity.Role;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The one place that decides who can see a ticket and what they can do with it (SPEC sections 3 and 6). */
@Component
@RequiredArgsConstructor
public class TicketAccess {

    private final TicketRepository ticketRepository;
    private final TenantService tenantService;

    /** Answers "not found" for a ticket the user may not see, so its existence isn't revealed. */
    public Ticket getVisible(UUID ticketId, CurrentUser user) {
        return ticketRepository.findByIdAndTenantId(ticketId, user.tenantId())
                .filter(ticket -> canView(ticket, user))
                .orElseThrow(TicketAccess::notFound);
    }

    /** Like getVisible, but locks the ticket until the transaction ends. Use it before any change. */
    public Ticket getForUpdate(UUID ticketId, CurrentUser user) {
        return ticketRepository.findForUpdate(ticketId, user.tenantId())
                .filter(ticket -> canView(ticket, user))
                .orElseThrow(TicketAccess::notFound);
    }

    public TicketActions actions(Ticket ticket, CurrentUser user) {
        boolean open = ticket.getStatus() != CLOSED;
        boolean customer = user.role() == Role.CUSTOMER;
        boolean manager = isManager(user);
        boolean handles = manager || (user.role() == Role.AGENT && ticket.isAssignedTo(user.id()));
        boolean ai = !customer && tenantService.getById(user.tenantId()).isAiEnabled();
        return new TicketActions(
                open && (customer || handles),
                open && !customer,
                open && user.role() == Role.AGENT && ticket.getAssignee() == null,
                open && manager,
                open && handles,
                customer && ticket.getStatus() == RESOLVED,
                ai && open && handles,
                ai,
                customer ? customerStatuses(ticket) : handles ? staffStatuses(ticket) : Set.of());
    }

    private static boolean canView(Ticket ticket, CurrentUser user) {
        return switch (user.role()) {
            case CUSTOMER -> ticket.getCustomer().getId().equals(user.id());
            case AGENT -> ticket.getAssignee() == null || ticket.isAssignedTo(user.id());
            case TEAM_LEADER, COMPANY_ADMIN -> true;
        };
    }

    private static boolean isManager(CurrentUser user) {
        return user.role() == Role.TEAM_LEADER || user.role() == Role.COMPANY_ADMIN;
    }

    private static Set<TicketStatus> staffStatuses(Ticket ticket) {
        return switch (ticket.getStatus()) {
            case OPEN, WAITING_ON_CUSTOMER -> Set.of(IN_PROGRESS);
            case IN_PROGRESS -> Set.of(WAITING_ON_CUSTOMER, RESOLVED);
            case NEW, RESOLVED, CLOSED -> Set.of();
        };
    }

    private static Set<TicketStatus> customerStatuses(Ticket ticket) {
        return ticket.getStatus() == RESOLVED ? Set.of(IN_PROGRESS, CLOSED) : Set.of();
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("TICKET_NOT_FOUND", "Ticket not found");
    }
}
