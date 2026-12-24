package com.riskhan.desk_pilot_b.ticket.controller;

import com.riskhan.desk_pilot_b.common.dto.PageResponse;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.rating.dto.RatingDto;
import com.riskhan.desk_pilot_b.ticket.dto.AssigneeRequest;
import com.riskhan.desk_pilot_b.ticket.dto.CreateTicketRequest;
import com.riskhan.desk_pilot_b.ticket.dto.PriorityRequest;
import com.riskhan.desk_pilot_b.ticket.dto.StatusRequest;
import com.riskhan.desk_pilot_b.ticket.dto.SuggestionRequest;
import com.riskhan.desk_pilot_b.ticket.dto.TicketListItem;
import com.riskhan.desk_pilot_b.ticket.dto.TicketResponse;
import com.riskhan.desk_pilot_b.ticket.dto.TicketView;
import com.riskhan.desk_pilot_b.ticket.service.TicketService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Permissions depend on the ticket as well as the role, so TicketAccess checks them, not @PreAuthorize. */
@RestController
@RequestMapping("/api/v1/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @GetMapping
    public PageResponse<TicketListItem> list(
            @RequestParam(defaultValue = "OPEN") TicketView view,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @AuthenticationPrincipal CurrentUser user) {
        return ticketService.list(view, search, page, user);
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable UUID id, @AuthenticationPrincipal CurrentUser user) {
        return ticketService.get(id, user);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse create(
            @Valid @ModelAttribute CreateTicketRequest request,
            @RequestParam(required = false) List<MultipartFile> files,
            @AuthenticationPrincipal CurrentUser user) {
        return ticketService.create(request, files == null ? List.of() : files, user);
    }

    @PutMapping("/{id}/status")
    public TicketResponse changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody StatusRequest request,
            @AuthenticationPrincipal CurrentUser user) {
        return ticketService.changeStatus(id, request.status(), user);
    }

    @PutMapping("/{id}/priority")
    public TicketResponse changePriority(
            @PathVariable UUID id,
            @Valid @RequestBody PriorityRequest request,
            @AuthenticationPrincipal CurrentUser user) {
        return ticketService.changePriority(id, request.priority(), user);
    }

    @PostMapping("/{id}/take")
    public TicketResponse take(@PathVariable UUID id, @AuthenticationPrincipal CurrentUser user) {
        return ticketService.take(id, user);
    }

    @PutMapping("/{id}/assignee")
    public TicketResponse assign(
            @PathVariable UUID id,
            @Valid @RequestBody AssigneeRequest request,
            @AuthenticationPrincipal CurrentUser user) {
        return ticketService.assign(id, request.agentId(), user);
    }

    @PostMapping("/{id}/suggestion")
    public TicketResponse decideSuggestion(
            @PathVariable UUID id,
            @Valid @RequestBody SuggestionRequest request,
            @AuthenticationPrincipal CurrentUser user) {
        return ticketService.decideSuggestion(id, request.accept(), user);
    }

    @PostMapping("/{id}/rating")
    public TicketResponse rate(
            @PathVariable UUID id, @Valid @RequestBody RatingDto rating, @AuthenticationPrincipal CurrentUser user) {
        return ticketService.rate(id, rating, user);
    }
}
