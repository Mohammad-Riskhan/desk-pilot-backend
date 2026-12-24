package com.riskhan.desk_pilot_b.ticket.repository;

import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, UUID>, JpaSpecificationExecutor<Ticket> {

    @EntityGraph(attributePaths = {"category", "customer", "assignee", "suggestedCategory"})
    Optional<Ticket> findByIdAndTenantId(UUID id, UUID tenantId);

    /** Makes changes to one ticket wait for each other, so two agents cannot take it together. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id = :id and t.tenantId = :tenantId")
    Optional<Ticket> findForUpdate(UUID id, UUID tenantId);

    /** For the SLA job only: it works for every company. */
    @Query("select t.id from Ticket t where t.pausedAt is null order by t.createdAt")
    List<UUID> findIdsWithRunningTimer();

    /** For the SLA job only. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id = :id")
    Optional<Ticket> findForSlaCheck(UUID id);

    @Override
    @EntityGraph(attributePaths = {"category", "customer", "assignee"})
    Page<Ticket> findAll(Specification<Ticket> spec, Pageable pageable);
}
