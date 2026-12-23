package com.riskhan.desk_pilot_b.tenant.service;

import com.riskhan.desk_pilot_b.tenant.entity.Tenant;
import java.util.Optional;
import java.util.UUID;

public interface TenantService {

    Tenant create(String name, String code);

    Optional<Tenant> findByCode(String code);

    Tenant getById(UUID id);

    int nextTicketNumber(UUID id);
}
