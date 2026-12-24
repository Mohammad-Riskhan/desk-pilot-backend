package com.riskhan.desk_pilot_b.report.dto;

import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import java.time.LocalDate;
import java.util.List;

/** Averages and percentages are null when there is nothing to calculate them from. */
public record ReportResponse(
        Summary summary,
        List<Day> daily,
        List<StatusCount> backlogByStatus,
        List<PriorityCount> backlogByPriority,
        List<AgentRow> agents,
        List<Satisfaction> satisfactionByCategory,
        List<Satisfaction> satisfactionByAgent) {

    /**
     * @param avgFirstResponseMinutes of the tickets created in the period
     * @param avgResolutionMinutes of the tickets resolved in the period, without waiting on the customer
     * @param slaMetPercent of the tickets resolved in the period
     */
    public record Summary(
            int created,
            int resolved,
            Double avgFirstResponseMinutes,
            Double avgResolutionMinutes,
            Double slaMetPercent,
            Double avgRating,
            int ratings) {
    }

    public record Day(LocalDate date, int created, int resolved) {
    }

    /** Open tickets right now, whatever the period. */
    public record StatusCount(TicketStatus status, int count) {
    }

    public record PriorityCount(Priority priority, int count) {
    }

    /** Counts tickets for the agent who has them now. */
    public record AgentRow(
            String name, int resolved, Double avgHandlingMinutes, Double avgRating, int slaBreaches) {
    }

    /**
     * @param lowRatings 1 or 2 stars
     * @param unhappyTickets created in the period by a customer who sounded angry to the AI
     */
    public record Satisfaction(String name, int ratings, int lowRatings, Double avgRating, int unhappyTickets) {
    }
}
