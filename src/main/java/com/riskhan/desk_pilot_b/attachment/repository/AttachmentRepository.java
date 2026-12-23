package com.riskhan.desk_pilot_b.attachment.repository;

import com.riskhan.desk_pilot_b.attachment.entity.Attachment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {

    @EntityGraph(attributePaths = "message")
    Optional<Attachment> findByIdAndTenantId(UUID id, UUID tenantId);
}
