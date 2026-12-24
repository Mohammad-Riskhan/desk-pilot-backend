package com.riskhan.desk_pilot_b.audit.service;

import com.riskhan.desk_pilot_b.audit.dto.AuditEntryResponse;
import com.riskhan.desk_pilot_b.audit.entity.AuditAction;
import com.riskhan.desk_pilot_b.common.dto.PageResponse;
import java.util.UUID;

public interface AuditService {

    /** Records something that has no before and after, such as a login. */
    void record(UUID tenantId, UUID actorId, AuditAction action, String subject);

    /**
     * Records a change, in the same transaction as the change itself. Does nothing if both values are equal,
     * except for an escalation: an urgent ticket stays urgent.
     *
     * @param actorId null when the system made the change
     */
    void recordChange(UUID tenantId, UUID actorId, AuditAction action, String subject, String before, String after);

    /** Newest first. A null action matches all of them. */
    PageResponse<AuditEntryResponse> search(AuditAction action, String search, int page, UUID tenantId);
}
