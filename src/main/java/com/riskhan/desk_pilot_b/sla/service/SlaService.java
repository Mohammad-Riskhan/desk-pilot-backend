package com.riskhan.desk_pilot_b.sla.service;

import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.sla.dto.SlaTargetDto;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import java.util.List;
import java.util.UUID;

public interface SlaService {

    /** Gives a new company the default targets of SPEC section 6. */
    void createDefaults(UUID tenantId);

    /** The most urgent priority first. */
    List<SlaTargetDto> list(UUID tenantId);

    /** Existing tickets keep their deadlines. */
    List<SlaTargetDto> update(List<SlaTargetDto> targets, CurrentUser user);

    /** Sets the ticket's deadlines from the target of its current priority. */
    void setDeadlines(Ticket ticket);
}
