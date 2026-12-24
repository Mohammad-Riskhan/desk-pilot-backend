package com.riskhan.desk_pilot_b.sla.repository;

import com.riskhan.desk_pilot_b.sla.entity.SlaTarget;
import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SlaTargetRepository extends JpaRepository<SlaTarget, UUID> {

    List<SlaTarget> findByTenantId(UUID tenantId);

    SlaTarget findByTenantIdAndPriority(UUID tenantId, Priority priority);
}
