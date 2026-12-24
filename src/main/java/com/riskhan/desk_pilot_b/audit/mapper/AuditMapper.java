package com.riskhan.desk_pilot_b.audit.mapper;

import com.riskhan.desk_pilot_b.audit.dto.AuditEntryResponse;
import com.riskhan.desk_pilot_b.audit.entity.AuditEntry;
import org.springframework.stereotype.Component;

@Component
public class AuditMapper {

    public AuditEntryResponse toResponse(AuditEntry entry) {
        return new AuditEntryResponse(
                entry.getId(),
                entry.getAction(),
                entry.getActor() == null ? null : entry.getActor().getFullName(),
                entry.getSubject(),
                entry.getBeforeValue(),
                entry.getAfterValue(),
                entry.getCreatedAt());
    }
}
