package com.riskhan.desk_pilot_b.tenant.service.impl;

import com.riskhan.desk_pilot_b.audit.entity.AuditAction;
import com.riskhan.desk_pilot_b.audit.service.AuditService;
import com.riskhan.desk_pilot_b.common.exception.BusinessRuleException;
import com.riskhan.desk_pilot_b.common.exception.ResourceNotFoundException;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.tenant.dto.CompanySettings;
import com.riskhan.desk_pilot_b.tenant.entity.Tenant;
import com.riskhan.desk_pilot_b.tenant.repository.TenantRepository;
import com.riskhan.desk_pilot_b.tenant.service.TenantService;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;
    private final AuditService auditService;

    @Override
    @Transactional
    public Tenant create(String name, String code) {
        String normalizedCode = normalize(code);
        if (tenantRepository.existsByCode(normalizedCode)) {
            throw new BusinessRuleException("COMPANY_CODE_TAKEN", "This company code is already taken");
        }
        Tenant tenant = new Tenant();
        tenant.setName(name.trim());
        tenant.setCode(normalizedCode);
        return tenantRepository.save(tenant);
    }

    @Override
    public Optional<Tenant> findByCode(String code) {
        return tenantRepository.findByCode(normalize(code));
    }

    @Override
    public Tenant getById(UUID id) {
        return tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("COMPANY_NOT_FOUND", "Company not found"));
    }

    @Override
    @Transactional
    public int nextTicketNumber(UUID id) {
        return tenantRepository.nextTicketNumber(id);
    }

    @Override
    public CompanySettings getSettings(UUID id) {
        return toSettings(getById(id));
    }

    @Override
    @Transactional
    public CompanySettings updateSettings(CompanySettings settings, CurrentUser user) {
        Tenant tenant = getById(user.tenantId());
        CompanySettings before = toSettings(tenant);
        tenant.setName(settings.companyName().trim());
        tenant.setAiEnabled(settings.aiEnabled());
        recordChange(user, AuditAction.COMPANY_RENAMED, tenant, before.companyName(), tenant.getName());
        recordChange(
                user, AuditAction.AI_SWITCHED, tenant, before.aiEnabled().toString(), settings.aiEnabled().toString());
        return toSettings(tenant);
    }

    private void recordChange(CurrentUser user, AuditAction action, Tenant tenant, String before, String after) {
        auditService.recordChange(tenant.getId(), user.id(), action, tenant.getName(), before, after);
    }

    private static CompanySettings toSettings(Tenant tenant) {
        return new CompanySettings(tenant.getName(), tenant.isAiEnabled());
    }

    private static String normalize(String code) {
        return code.trim().toLowerCase(Locale.ROOT);
    }
}
