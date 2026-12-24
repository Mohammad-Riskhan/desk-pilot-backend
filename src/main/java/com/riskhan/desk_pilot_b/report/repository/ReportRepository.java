package com.riskhan.desk_pilot_b.report.repository;

import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ReportRepository extends Repository<Ticket, UUID> {

    /** Tickets that were created, resolved or rated in the period, and all tickets that are open now. */
    @Query("""
            select new com.riskhan.desk_pilot_b.report.repository.TicketFact(
                t.status, t.priority, c.id, c.name, a.id, a.fullName,
                t.createdAt, t.firstResponseDueAt, t.firstRespondedAt, t.resolutionDueAt, t.resolvedAt,
                t.pausedSeconds, r.stars, r.createdAt, t.unhappy)
            from Ticket t
            join t.category c
            left join t.assignee a
            left join Rating r on r.ticketId = t.id
            where t.tenantId = :tenantId
              and ((t.createdAt >= :from and t.createdAt < :to)
                or (t.resolvedAt >= :from and t.resolvedAt < :to)
                or (r.createdAt >= :from and r.createdAt < :to)
                or t.resolvedAt is null)
            """)
    List<TicketFact> findFacts(UUID tenantId, Instant from, Instant to);
}
