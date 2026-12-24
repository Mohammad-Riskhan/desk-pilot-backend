package com.riskhan.desk_pilot_b.audit.entity;

/** What happened. The comment says what the subject and the before and after values hold. */
public enum AuditAction {
    /** The user's name */
    LOGIN,
    /** The ticket's key, and statuses */
    TICKET_STATUS_CHANGED,
    /** The ticket's key, and priorities */
    TICKET_PRIORITY_CHANGED,
    /** The ticket's key, and category names */
    TICKET_CATEGORY_CHANGED,
    /** The ticket's key, and agent names */
    TICKET_ASSIGNED,
    /** The ticket's key, and priorities */
    TICKET_ESCALATED,
    /** The new user's name, and the role */
    USER_CREATED,
    /** The user's new name, and names */
    USER_RENAMED,
    /** The user's name, and roles */
    USER_ROLE_CHANGED,
    /** The agent's name, and category names. Empty means all categories. */
    USER_CATEGORIES_CHANGED,
    /** The category's name, and the default priority */
    CATEGORY_CREATED,
    /** The category's new name, and names */
    CATEGORY_RENAMED,
    /** The category's name, and priorities */
    CATEGORY_PRIORITY_CHANGED,
    /** The priority, and "first response / resolution" in minutes */
    SLA_TARGET_CHANGED,
    /** The company's new name, and names */
    COMPANY_RENAMED,
    /** The company's name, and true or false */
    AI_SWITCHED
}
