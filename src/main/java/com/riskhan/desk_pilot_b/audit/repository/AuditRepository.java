package com.riskhan.desk_pilot_b.audit.repository;

import com.riskhan.desk_pilot_b.audit.entity.AuditAction;
import com.riskhan.desk_pilot_b.audit.entity.AuditEntry;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Has no methods to change or delete entries, on purpose (FR-28). */
public interface AuditRepository extends Repository<AuditEntry, UUID> {

    AuditEntry save(AuditEntry entry);

    /** The search text must be lower case. An empty text matches every entry. */
    @Query(
            value = """
                    select e from AuditEntry e left join fetch e.actor a
                    where e.tenantId = :tenantId and e.action in :actions
                      and (locate(:search, lower(e.subject)) > 0 or locate(:search, lower(a.fullName)) > 0)
                    order by e.createdAt desc, e.id
                    """,
            countQuery = """
                    select count(e) from AuditEntry e left join e.actor a
                    where e.tenantId = :tenantId and e.action in :actions
                      and (locate(:search, lower(e.subject)) > 0 or locate(:search, lower(a.fullName)) > 0)
                    """)
    Page<AuditEntry> search(UUID tenantId, Collection<AuditAction> actions, String search, Pageable pageable);
}
