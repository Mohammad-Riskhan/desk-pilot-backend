package com.riskhan.desk_pilot_b.message.entity;

public enum MessageType {
    /** Seen by the customer and staff. */
    PUBLIC,
    /** An internal note, seen by staff only. */
    NOTE,
    /** Something that happened to the ticket, such as a status change. */
    EVENT
}
