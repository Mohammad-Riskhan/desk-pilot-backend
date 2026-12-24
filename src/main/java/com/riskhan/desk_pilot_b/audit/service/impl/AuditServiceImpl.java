package com.riskhan.desk_pilot_b.audit.service.impl;

import com.riskhan.desk_pilot_b.audit.dto.AuditEntryResponse;
import com.riskhan.desk_pilot_b.audit.entity.AuditAction;
import com.riskhan.desk_pilot_b.audit.entity.AuditEntry;
import com.riskhan.desk_pilot_b.audit.mapper.AuditMapper;
import com.riskhan.desk_pilot_b.audit.repository.AuditRepository;
import com.riskhan.desk_pilot_b.audit.service.AuditService;
import com.riskhan.desk_pilot_b.common.dto.PageResponse;
import com.riskhan.desk_pilot_b.user.repository.UserRepository;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditServiceImpl implements AuditService {

    private static final int PAGE_SIZE = 20;

    private final AuditRepository auditRepository;
    private final AuditMapper auditMapper;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public void record(UUID tenantId, UUID actorId, AuditAction action, String subject) {
        save(tenantId, actorId, action, subject, null, null);
    }

    @Override
    @Transactional
    public void recordChange(
            UUID tenantId, UUID actorId, AuditAction action, String subject, String before, String after) {
        if (action == AuditAction.TICKET_ESCALATED || !Objects.equals(before, after)) {
            save(tenantId, actorId, action, subject, before, after);
        }
    }

    @Override
    public PageResponse<AuditEntryResponse> search(AuditAction action, String search, int page, UUID tenantId) {
        Set<AuditAction> actions = action == null ? EnumSet.allOf(AuditAction.class) : EnumSet.of(action);
        return PageResponse.of(
                auditRepository.search(
                        tenantId, actions, search.trim().toLowerCase(Locale.ROOT), PageRequest.of(page, PAGE_SIZE)),
                auditMapper::toResponse);
    }

    private void save(
            UUID tenantId, UUID actorId, AuditAction action, String subject, String before, String after) {
        AuditEntry entry = new AuditEntry();
        entry.setTenantId(tenantId);
        entry.setActor(actorId == null ? null : userRepository.getReferenceById(actorId));
        entry.setAction(action);
        entry.setSubject(subject);
        entry.setBeforeValue(before);
        entry.setAfterValue(after);
        auditRepository.save(entry);
    }
}
