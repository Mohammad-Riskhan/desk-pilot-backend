package com.riskhan.desk_pilot_b.ai.service;

import com.riskhan.desk_pilot_b.ai.dto.ReplyDraft;
import com.riskhan.desk_pilot_b.ai.dto.ThreadSummary;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.ticket.service.TicketCreated;
import java.util.UUID;

/** The AI features (SPEC section 7). They only suggest; a person decides. */
public interface AiService {

    /** Suggests a category and a priority for a new ticket, and flags an unhappy customer. */
    void triage(TicketCreated ticket);

    /** Writes a reply in the customer's language. It is only shown to staff, never sent. */
    ReplyDraft draftReply(UUID ticketId, CurrentUser user);

    ThreadSummary summarize(UUID ticketId, CurrentUser user);
}
