package com.riskhan.desk_pilot_b.message.controller;

import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.message.dto.MessageRequest;
import com.riskhan.desk_pilot_b.message.dto.MessageResponse;
import com.riskhan.desk_pilot_b.message.service.MessageService;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/tickets/{ticketId}/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @GetMapping
    public List<MessageResponse> list(@PathVariable UUID ticketId, @AuthenticationPrincipal CurrentUser user) {
        return messageService.list(ticketId, user);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse add(
            @PathVariable UUID ticketId,
            @Valid @ModelAttribute MessageRequest request,
            @RequestParam(required = false) List<MultipartFile> files,
            @AuthenticationPrincipal CurrentUser user) {
        return messageService.add(ticketId, request, files == null ? List.of() : files, user);
    }
}
