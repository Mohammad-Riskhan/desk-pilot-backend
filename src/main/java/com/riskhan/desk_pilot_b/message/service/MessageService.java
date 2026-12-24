package com.riskhan.desk_pilot_b.message.service;

import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.message.dto.MessageRequest;
import com.riskhan.desk_pilot_b.message.dto.MessageResponse;
import com.riskhan.desk_pilot_b.message.entity.EventType;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import com.riskhan.desk_pilot_b.user.entity.User;
import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

public interface MessageService {

    /** The whole thread in time order. Customers don't get internal notes or escalations. */
    List<MessageResponse> list(UUID ticketId, CurrentUser user);

    /**
     * Adds a reply or an internal note. A first staff reply starts an open ticket, and a customer's reply puts a
     * waiting or resolved ticket back in progress.
     */
    MessageResponse add(UUID ticketId, MessageRequest request, List<MultipartFile> files, CurrentUser user);

    /** Saves the ticket's description as the first message of the thread. */
    void addDescription(Ticket ticket, User author, String description, List<MultipartFile> files);

    /**
     * Adds a ticket change to the thread and to the audit log.
     *
     * @param actor null for an event that the system triggered
     * @param before null if there was no value, for example no agent
     */
    void addEvent(Ticket ticket, User actor, EventType type, String before, String after);
}
