package com.riskhan.desk_pilot_b.message.mapper;

import com.riskhan.desk_pilot_b.message.dto.MessageResponse;
import com.riskhan.desk_pilot_b.message.entity.Message;
import com.riskhan.desk_pilot_b.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class MessageMapper {

    public MessageResponse toResponse(Message message) {
        User author = message.getAuthor();
        return new MessageResponse(
                message.getId(),
                message.getType(),
                author == null ? null : author.getId(),
                author == null ? null : author.getFullName(),
                author == null ? null : author.getRole(),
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
