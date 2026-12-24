package com.riskhan.desk_pilot_b.message.entity;

import com.riskhan.desk_pilot_b.audit.entity.AuditAction;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The event value holds the new status, the agent's name, the category's name or the new priority (also for
 * an escalation). */
@Getter
@RequiredArgsConstructor
public enum EventType {
    STATUS_CHANGED(AuditAction.TICKET_STATUS_CHANGED),
    ASSIGNED(AuditAction.TICKET_ASSIGNED),
    PRIORITY_CHANGED(AuditAction.TICKET_PRIORITY_CHANGED),
    CATEGORY_CHANGED(AuditAction.TICKET_CATEGORY_CHANGED),
    /** An SLA deadline was missed. Customers don't see this one. */
    ESCALATED(AuditAction.TICKET_ESCALATED);

    private final AuditAction auditAction;
}
