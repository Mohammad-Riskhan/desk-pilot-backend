package com.riskhan.desk_pilot_b.ticket.mapper;

import com.riskhan.desk_pilot_b.ticket.dto.TicketActions;
import com.riskhan.desk_pilot_b.ticket.dto.TicketListItem;
import com.riskhan.desk_pilot_b.ticket.dto.TicketResponse;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class TicketMapper {

    public TicketListItem toListItem(Ticket ticket, String companyCode) {
        return new TicketListItem(
                ticket.getId(),
                companyCode.toUpperCase(Locale.ROOT) + "-" + ticket.getNumber(),
                ticket.getSubject(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getCategory().getName(),
                ticket.getCustomer().getFullName(),
                ticket.getAssignee() == null ? null : ticket.getAssignee().getFullName(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt());
    }

    public TicketResponse toResponse(Ticket ticket, String companyCode, TicketActions actions) {
        return new TicketResponse(
                toListItem(ticket, companyCode),
                ticket.getAssignee() == null ? null : ticket.getAssignee().getId(),
                actions);
    }
}
