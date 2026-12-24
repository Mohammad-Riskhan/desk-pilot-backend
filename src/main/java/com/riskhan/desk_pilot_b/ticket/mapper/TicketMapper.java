package com.riskhan.desk_pilot_b.ticket.mapper;

import com.riskhan.desk_pilot_b.category.entity.Category;
import com.riskhan.desk_pilot_b.rating.dto.RatingDto;
import com.riskhan.desk_pilot_b.ticket.dto.SlaInfo;
import com.riskhan.desk_pilot_b.ticket.dto.TicketActions;
import com.riskhan.desk_pilot_b.ticket.dto.TicketListItem;
import com.riskhan.desk_pilot_b.ticket.dto.TicketResponse;
import com.riskhan.desk_pilot_b.ticket.dto.TriageSuggestion;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import org.springframework.stereotype.Component;

@Component
public class TicketMapper {

    public TicketListItem toListItem(Ticket ticket, String companyCode, boolean forStaff) {
        return new TicketListItem(
                ticket.getId(),
                ticket.key(companyCode),
                ticket.getSubject(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getCategory().getName(),
                ticket.getCustomer().getFullName(),
                ticket.getAssignee() == null ? null : ticket.getAssignee().getFullName(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                forStaff ? toSlaInfo(ticket) : null,
                forStaff && ticket.isUnhappy());
    }

    private static SlaInfo toSlaInfo(Ticket ticket) {
        return new SlaInfo(
                ticket.getFirstResponseDueAt(),
                ticket.getFirstRespondedAt(),
                ticket.getResolutionDueAt(),
                ticket.getResolvedAt(),
                !ticket.isTimerRunning(),
                ticket.getEscalatedAt() != null);
    }

    public TicketResponse toResponse(
            Ticket ticket, String companyCode, boolean forStaff, TicketActions actions, RatingDto rating) {
        return new TicketResponse(
                toListItem(ticket, companyCode, forStaff),
                ticket.getAssignee() == null ? null : ticket.getAssignee().getId(),
                actions,
                rating,
                actions.changePriority() ? toSuggestion(ticket) : null);
    }

    /** Leaves out what the ticket already has. */
    private static TriageSuggestion toSuggestion(Ticket ticket) {
        Category category = ticket.getSuggestedCategory();
        boolean newCategory = category != null && !category.getId().equals(ticket.getCategory().getId());
        boolean newPriority =
                ticket.getSuggestedPriority() != null && ticket.getSuggestedPriority() != ticket.getPriority();
        return newCategory || newPriority
                ? new TriageSuggestion(
                        newCategory ? category.getName() : null, newPriority ? ticket.getSuggestedPriority() : null)
                : null;
    }
}
