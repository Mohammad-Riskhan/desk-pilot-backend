package com.riskhan.desk_pilot_b.message.entity;

/** The event value holds the new status, the agent's name or the new priority (also for an escalation). */
public enum EventType {
    STATUS_CHANGED,
    ASSIGNED,
    PRIORITY_CHANGED,
    /** An SLA deadline was missed. Customers don't see this one. */
    ESCALATED
}
