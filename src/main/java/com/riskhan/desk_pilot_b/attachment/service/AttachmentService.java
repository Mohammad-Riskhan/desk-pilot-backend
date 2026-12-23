package com.riskhan.desk_pilot_b.attachment.service;

import com.riskhan.desk_pilot_b.attachment.dto.AttachmentFile;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.message.entity.Message;
import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

public interface AttachmentService {

    /** Checks the files and saves them with the message. */
    void store(Message message, List<MultipartFile> files);

    /** Returns the file if the user can see the message it belongs to. */
    AttachmentFile open(UUID id, CurrentUser user);
}
