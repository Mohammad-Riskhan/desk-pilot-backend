package com.riskhan.desk_pilot_b.report.service.impl;

import com.riskhan.desk_pilot_b.common.exception.BusinessRuleException;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.report.dto.ReportFilter;
import com.riskhan.desk_pilot_b.report.dto.ReportResponse;
import com.riskhan.desk_pilot_b.report.repository.ReportRepository;
import com.riskhan.desk_pilot_b.report.repository.TicketFact;
import com.riskhan.desk_pilot_b.report.service.ReportService;
import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import com.riskhan.desk_pilot_b.ticket.entity.TicketStatus;
import com.riskhan.desk_pilot_b.user.entity.Role;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads the tickets of the period and counts them in Java, which is fast enough for a demo. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private static final int LOW_RATING = 2;

    private final ReportRepository reportRepository;

    @Override
    public ReportResponse create(ReportFilter filter, CurrentUser user) {
        if (filter.to().isBefore(filter.from()) || filter.to().isAfter(filter.from().plusYears(1))) {
            throw new BusinessRuleException("REPORT_PERIOD_INVALID", "The period must be between 1 day and 1 year");
        }
        UUID agentId = user.role() == Role.AGENT ? user.id() : filter.agentId();
        Instant from = filter.from().atStartOfDay(filter.zone()).toInstant();
        Instant to = filter.to().plusDays(1).atStartOfDay(filter.zone()).toInstant();
        Predicate<Instant> inPeriod = time -> time != null && !time.isBefore(from) && time.isBefore(to);

        List<TicketFact> tickets = reportRepository.findFacts(user.tenantId(), from, to).stream()
                .filter(ticket -> filter.categoryId() == null || filter.categoryId().equals(ticket.categoryId()))
                .filter(ticket -> agentId == null || agentId.equals(ticket.agentId()))
                .toList();
        List<TicketFact> created = tickets.stream().filter(t -> inPeriod.test(t.createdAt())).toList();
        List<TicketFact> resolved = tickets.stream().filter(t -> inPeriod.test(t.resolvedAt())).toList();
        List<TicketFact> rated = tickets.stream().filter(t -> inPeriod.test(t.ratedAt())).toList();
        List<TicketFact> unhappy = created.stream().filter(TicketFact::unhappy).toList();
        List<TicketFact> open = tickets.stream().filter(t -> t.resolvedAt() == null).toList();

        return new ReportResponse(
                new ReportResponse.Summary(
                        created.size(),
                        resolved.size(),
                        average(created.stream().filter(t -> t.firstRespondedAt() != null).toList(),
                                TicketFact::firstResponseMinutes),
                        average(resolved, TicketFact::resolutionMinutes),
                        average(resolved, t -> t.metSla() ? 100 : 0),
                        average(rated, TicketFact::stars),
                        rated.size()),
                daily(filter, created, resolved),
                Arrays.stream(TicketStatus.values())
                        .filter(status -> !TicketStatus.FINISHED.contains(status))
                        .map(status -> new ReportResponse.StatusCount(
                                status, count(open, t -> t.status() == status)))
                        .toList(),
                Arrays.stream(Priority.values())
                        .sorted(Comparator.reverseOrder())
                        .map(priority -> new ReportResponse.PriorityCount(
                                priority, count(open, t -> t.priority() == priority)))
                        .toList(),
                agents(resolved, rated),
                satisfaction(rated, unhappy, TicketFact::categoryId, TicketFact::categoryName),
                satisfaction(rated, unhappy, TicketFact::agentId, TicketFact::agentName));
    }

    private static List<ReportResponse.Day> daily(
            ReportFilter filter, List<TicketFact> created, List<TicketFact> resolved) {
        Map<LocalDate, Long> createdPerDay = perDay(filter, created, TicketFact::createdAt);
        Map<LocalDate, Long> resolvedPerDay = perDay(filter, resolved, TicketFact::resolvedAt);
        return filter.from().datesUntil(filter.to().plusDays(1))
                .map(date -> new ReportResponse.Day(
                        date,
                        createdPerDay.getOrDefault(date, 0L).intValue(),
                        resolvedPerDay.getOrDefault(date, 0L).intValue()))
                .toList();
    }

    private static Map<LocalDate, Long> perDay(
            ReportFilter filter, List<TicketFact> tickets, Function<TicketFact, Instant> time) {
        return tickets.stream().collect(Collectors.groupingBy(
                ticket -> time.apply(ticket).atZone(filter.zone()).toLocalDate(), Collectors.counting()));
    }

    private static List<ReportResponse.AgentRow> agents(List<TicketFact> resolved, List<TicketFact> rated) {
        Map<UUID, List<TicketFact>> resolvedByAgent = groupBy(resolved, TicketFact::agentId);
        Map<UUID, List<TicketFact>> ratedByAgent = groupBy(rated, TicketFact::agentId);
        // A ticket can be resolved in one period and rated in the next, so an agent may be in only one of the maps
        return Stream.concat(
                        resolvedByAgent.keySet().stream(), ratedByAgent.keySet().stream())
                .distinct()
                .map(id -> {
                    List<TicketFact> handled = resolvedByAgent.getOrDefault(id, List.of());
                    List<TicketFact> ratings = ratedByAgent.getOrDefault(id, List.of());
                    return new ReportResponse.AgentRow(
                            (handled.isEmpty() ? ratings : handled).get(0).agentName(),
                            handled.size(),
                            average(handled, TicketFact::resolutionMinutes),
                            average(ratings, TicketFact::stars),
                            count(handled, t -> !t.metSla()));
                })
                .sorted(Comparator.comparingInt(ReportResponse.AgentRow::resolved).reversed()
                        .thenComparing(ReportResponse.AgentRow::name))
                .toList();
    }

    /** The unhappiest first. */
    private static List<ReportResponse.Satisfaction> satisfaction(
            List<TicketFact> rated,
            List<TicketFact> unhappy,
            Function<TicketFact, UUID> id,
            Function<TicketFact, String> name) {
        Map<UUID, List<TicketFact>> ratedGroups = groupBy(rated, id);
        Map<UUID, List<TicketFact>> unhappyGroups = groupBy(unhappy, id);
        return Stream.concat(ratedGroups.keySet().stream(), unhappyGroups.keySet().stream())
                .distinct()
                .map(key -> {
                    List<TicketFact> ratings = ratedGroups.getOrDefault(key, List.of());
                    List<TicketFact> unhappyTickets = unhappyGroups.getOrDefault(key, List.of());
                    return new ReportResponse.Satisfaction(
                            name.apply((ratings.isEmpty() ? unhappyTickets : ratings).get(0)),
                            ratings.size(),
                            count(ratings, t -> t.stars() <= LOW_RATING),
                            average(ratings, TicketFact::stars),
                            unhappyTickets.size());
                })
                .sorted(Comparator.comparingInt(
                                (ReportResponse.Satisfaction group) -> group.lowRatings() + group.unhappyTickets())
                        .reversed()
                        .thenComparing(
                                ReportResponse.Satisfaction::avgRating,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(ReportResponse.Satisfaction::name))
                .toList();
    }

    /** Leaves out tickets without an id, which are the unassigned ones. */
    private static Map<UUID, List<TicketFact>> groupBy(List<TicketFact> tickets, Function<TicketFact, UUID> id) {
        return tickets.stream().filter(t -> id.apply(t) != null).collect(Collectors.groupingBy(id));
    }

    private static int count(Collection<TicketFact> tickets, Predicate<TicketFact> condition) {
        return (int) tickets.stream().filter(condition).count();
    }

    private static Double average(Collection<TicketFact> tickets, ToDoubleFunction<TicketFact> value) {
        return tickets.isEmpty() ? null : tickets.stream().mapToDouble(value).average().orElseThrow();
    }
}
