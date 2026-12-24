package com.riskhan.desk_pilot_b.notification.repository;

import com.riskhan.desk_pilot_b.notification.entity.Notification;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    @EntityGraph(attributePaths = "ticket")
    List<Notification> findTop20ByUserIdAndTenantIdOrderByCreatedAtDesc(UUID userId, UUID tenantId);

    long countByUserIdAndTenantIdAndReadAtIsNull(UUID userId, UUID tenantId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Notification n set n.readAt = :now
            where n.userId = :userId and n.tenantId = :tenantId and n.readAt is null
            """)
    void markAllRead(UUID userId, UUID tenantId, Instant now);

    /** Marks everything about one ticket as read, because the user has opened it. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Notification n set n.readAt = :now
            where n.userId = :userId and n.tenantId = :tenantId and n.ticket.id = :ticketId and n.readAt is null
            """)
    void markTicketRead(UUID userId, UUID tenantId, UUID ticketId, Instant now);
}
