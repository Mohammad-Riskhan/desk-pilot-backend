package com.riskhan.desk_pilot_b.message.mapper;

import com.riskhan.desk_pilot_b.message.dto.MessageResponse;
import com.riskhan.desk_pilot_b.message.entity.Message;
import org.springframework.stereotype.Component;

@Component
public class MessageMapper {

    public MessageResponse toResponse(Message message) {
        return new MessageResponse(
                message.getId(),
                message.getType(),
                message.getAuthor().getId(),
                message.getAuthor().getFullName(),
                message.getAuthor().getRole(),
                message.getBody(),
                message.getEventType(),
                message.getEventValue(),
                message.getCreatedAt(),
                message.getAttachments().stream()
                        .map(file -> new MessageResponse.AttachmentInfo(
                                file.getId(), file.getFileName(), file.getSizeBytes()))
                        .toList());
    }
}
