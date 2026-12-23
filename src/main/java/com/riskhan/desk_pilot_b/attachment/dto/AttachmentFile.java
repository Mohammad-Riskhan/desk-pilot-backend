package com.riskhan.desk_pilot_b.attachment.dto;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

/** A file ready to be downloaded. */
public record AttachmentFile(String fileName, MediaType mediaType, Resource content) {
}
