package com.riskhan.desk_pilot_b.tenant.repository;

import com.riskhan.desk_pilot_b.tenant.entity.Tenant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    Optional<Tenant> findByCode(String code);

    boolean existsByCode(String code);

    /** Counts up and returns the new number in one statement, so two tickets never get the same one. */
    @Query(
            value = "update tenants set last_ticket_number = last_ticket_number + 1 where id = :id"
                    + " returning last_ticket_number",
            nativeQuery = true)
    int nextTicketNumber(UUID id);
}
