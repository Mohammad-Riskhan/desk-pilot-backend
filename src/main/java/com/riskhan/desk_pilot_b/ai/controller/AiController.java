package com.riskhan.desk_pilot_b.ai.controller;

import com.riskhan.desk_pilot_b.ai.dto.ReplyDraft;
import com.riskhan.desk_pilot_b.ai.dto.ThreadSummary;
import com.riskhan.desk_pilot_b.ai.service.AiService;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** TicketAccess checks the permissions, as for the other ticket endpoints. */
@RestController
@RequestMapping("/api/v1/tickets/{ticketId}/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    @PostMapping("/draft")
    public ReplyDraft draftReply(@PathVariable UUID ticketId, @AuthenticationPrincipal CurrentUser user) {
        return aiService.draftReply(ticketId, user);
    }

    @PostMapping("/summary")
    public ThreadSummary summarize(@PathVariable UUID ticketId, @AuthenticationPrincipal CurrentUser user) {
        return aiService.summarize(ticketId, user);
    }
}
