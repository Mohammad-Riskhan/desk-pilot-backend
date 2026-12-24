package com.riskhan.desk_pilot_b.ticket.service;

import com.riskhan.desk_pilot_b.common.dto.PageResponse;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.rating.dto.RatingDto;
import com.riskhan.desk_pilot_b.ticket.dto.CreateTicketRequest;
import com.riskhan.desk_pilot_b.ticket.dto.TicketListItem;
import com.riskhan.desk_pilot_b.ticket.dto.TicketResponse;
import com.riskhan.desk_pilot_b.ticket.dto.TicketView;
import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

public interface TicketService {

    /** Customers get all their own tickets, newest activity first; the view applies to staff only. */
    PageResponse<TicketListItem> list(TicketView view, String search, int page, CurrentUser user);

    TicketResponse get(UUID id, CurrentUser user);

    TicketResponse create(CreateTicketRequest request, List<MultipartFile> files, CurrentUser user);

    TicketResponse changeStatus(UUID id, TicketStatus status, CurrentUser user);

    TicketResponse changePriority(UUID id, Priority priority, CurrentUser user);

    /** An agent takes an unassigned ticket. */
    TicketResponse take(UUID id, CurrentUser user);

    /** A team leader or admin gives the ticket to an agent. */
    TicketResponse assign(UUID id, UUID agentId, CurrentUser user);

    /** The customer rates a resolved ticket, which also closes it. */
    TicketResponse rate(UUID id, RatingDto rating, CurrentUser user);

    /**
     * Keeps the result of the AI triage for staff. It changes nothing else.
     *
     * @param categoryId null if no category fits
     */
    void saveTriage(UUID id, UUID tenantId, UUID categoryId, Priority priority, boolean unhappy);

    /** Changes the ticket to the AI suggestion, or just removes the suggestion. */
    TicketResponse decideSuggestion(UUID id, boolean accept, CurrentUser user);
}
