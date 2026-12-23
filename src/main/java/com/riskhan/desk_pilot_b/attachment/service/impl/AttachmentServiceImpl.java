package com.riskhan.desk_pilot_b.attachment.service.impl;

import static java.util.Map.entry;

import com.riskhan.desk_pilot_b.attachment.dto.AttachmentFile;
import com.riskhan.desk_pilot_b.attachment.entity.Attachment;
import com.riskhan.desk_pilot_b.attachment.repository.AttachmentRepository;
import com.riskhan.desk_pilot_b.attachment.service.AttachmentService;
import com.riskhan.desk_pilot_b.common.exception.BusinessRuleException;
import com.riskhan.desk_pilot_b.common.exception.ResourceNotFoundException;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.message.entity.Message;
import com.riskhan.desk_pilot_b.message.entity.MessageType;
import com.riskhan.desk_pilot_b.ticket.service.TicketAccess;
import com.riskhan.desk_pilot_b.user.entity.Role;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
public class AttachmentServiceImpl implements AttachmentService {

    private static final int MAX_FILES = 5;
    private static final int MAX_NAME_LENGTH = 255;
    private static final String OFFICE = "application/vnd.openxmlformats-officedocument.";

    /** Allowed file extensions. The type is taken from here, never from the browser. */
    private static final Map<String, String> TYPES = Map.ofEntries(
            entry("png", "image/png"),
            entry("jpg", "image/jpeg"),
            entry("jpeg", "image/jpeg"),
            entry("gif", "image/gif"),
            entry("webp", "image/webp"),
            entry("pdf", "application/pdf"),
            entry("doc", "application/msword"),
            entry("docx", OFFICE + "wordprocessingml.document"),
            entry("xls", "application/vnd.ms-excel"),
            entry("xlsx", OFFICE + "spreadsheetml.sheet"),
            entry("ppt", "application/vnd.ms-powerpoint"),
            entry("pptx", OFFICE + "presentationml.presentation"));

    private final AttachmentRepository attachmentRepository;
    private final TicketAccess ticketAccess;
    private final Path uploadsDir;

    public AttachmentServiceImpl(
            AttachmentRepository attachmentRepository,
            TicketAccess ticketAccess,
            @Value("${app.uploads.dir}") Path uploadsDir) {
        this.attachmentRepository = attachmentRepository;
        this.ticketAccess = ticketAccess;
        this.uploadsDir = uploadsDir.toAbsolutePath();
    }

    @Override
    @Transactional
    public void store(Message message, List<MultipartFile> files) {
        if (files.size() > MAX_FILES) {
            throw new BusinessRuleException("TOO_MANY_FILES", "A message can have at most " + MAX_FILES + " files");
        }
        // Check every file before writing the first one
        files.forEach(file -> {
            if (!TYPES.containsKey(extension(cleanName(file)))) {
                throw new BusinessRuleException("FILE_TYPE_NOT_ALLOWED", "Only images, PDF and Office files are allowed");
            }
        });
        for (MultipartFile file : files) {
            Attachment attachment = new Attachment();
            attachment.setTenantId(message.getTenantId());
            attachment.setMessage(message);
            attachment.setFileName(cleanName(file));
            attachment.setSizeBytes(file.getSize());
            attachmentRepository.save(attachment);
            message.getAttachments().add(attachment);
            write(file, path(attachment));
        }
    }

    @Override
    public AttachmentFile open(UUID id, CurrentUser user) {
        Attachment attachment = attachmentRepository.findByIdAndTenantId(id, user.tenantId())
                .filter(file -> user.role() != Role.CUSTOMER || file.getMessage().getType() != MessageType.NOTE)
                .orElseThrow(AttachmentServiceImpl::notFound);
        ticketAccess.getVisible(attachment.getMessage().getTicket().getId(), user);
        FileSystemResource content = new FileSystemResource(path(attachment));
        if (!content.exists()) {
            throw notFound();
        }
        String type = TYPES.get(extension(attachment.getFileName()));
        return new AttachmentFile(attachment.getFileName(), MediaType.parseMediaType(type), content);
    }

    private Path path(Attachment attachment) {
        return uploadsDir.resolve(attachment.getTenantId().toString()).resolve(attachment.getId().toString());
    }

    private static void write(MultipartFile file, Path target) {
        try (InputStream content = file.getInputStream()) {
            Files.createDirectories(target.getParent());
            Files.copy(content, target);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not save the attachment", ex);
        }
    }

    /** Removes any folder from the name. A very long name keeps its end, which has the extension. */
    private static String cleanName(MultipartFile file) {
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String name = StringUtils.getFilename(original.replace('\\', '/')).replaceAll("\\p{Cntrl}", "").trim();
        return name.length() <= MAX_NAME_LENGTH ? name : name.substring(name.length() - MAX_NAME_LENGTH);
    }

    private static String extension(String fileName) {
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("ATTACHMENT_NOT_FOUND", "File not found");
    }
}
