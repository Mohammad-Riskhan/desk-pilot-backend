package com.riskhan.desk_pilot_b.sla.service.impl;

import com.riskhan.desk_pilot_b.common.exception.BusinessRuleException;
import com.riskhan.desk_pilot_b.sla.dto.SlaTargetDto;
import com.riskhan.desk_pilot_b.sla.entity.SlaTarget;
import com.riskhan.desk_pilot_b.sla.mapper.SlaTargetMapper;
import com.riskhan.desk_pilot_b.sla.repository.SlaTargetRepository;
import com.riskhan.desk_pilot_b.sla.service.SlaService;
import com.riskhan.desk_pilot_b.ticket.entity.Priority;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SlaServiceImpl implements SlaService {

    private static final List<SlaTargetDto> DEFAULTS = List.of(
            new SlaTargetDto(Priority.URGENT, 60, 4 * 60),
            new SlaTargetDto(Priority.HIGH, 4 * 60, 24 * 60),
            new SlaTargetDto(Priority.MEDIUM, 8 * 60, 48 * 60),
            new SlaTargetDto(Priority.LOW, 24 * 60, 72 * 60));

    private final SlaTargetRepository targetRepository;
    private final SlaTargetMapper targetMapper;

    @Override
    @Transactional
    public void createDefaults(UUID tenantId) {
        for (SlaTargetDto values : DEFAULTS) {
            SlaTarget target = new SlaTarget();
            target.setTenantId(tenantId);
            target.setPriority(values.priority());
            setMinutes(target, values);
            targetRepository.save(target);
        }
    }

    @Override
    public List<SlaTargetDto> list(UUID tenantId) {
        return targetRepository.findByTenantId(tenantId).stream()
                .sorted(Comparator.comparing(SlaTarget::getPriority).reversed())
                .map(targetMapper::toDto)
                .toList();
    }

    @Override
    @Transactional
    public List<SlaTargetDto> update(List<SlaTargetDto> targets, UUID tenantId) {
        Set<Priority> priorities = targets.stream().map(SlaTargetDto::priority).collect(Collectors.toSet());
        boolean complete = targets.size() == Priority.values().length && priorities.size() == targets.size();
        if (!complete || targets.stream().anyMatch(t -> t.resolutionMinutes() < t.firstResponseMinutes())) {
            throw new BusinessRuleException(
                    "SLA_TARGETS_INVALID",
                    "Send every priority once, with a resolution time of at least the first response time");
        }
        for (SlaTargetDto values : targets) {
            setMinutes(targetRepository.findByTenantIdAndPriority(tenantId, values.priority()), values);
        }
        return list(tenantId);
    }

    @Override
    public void setDeadlines(Ticket ticket) {
        SlaTarget target = targetRepository.findByTenantIdAndPriority(ticket.getTenantId(), ticket.getPriority());
        ticket.setDeadlines(
                Duration.ofMinutes(target.getFirstResponseMinutes()),
                Duration.ofMinutes(target.getResolutionMinutes()));
    }

    private static void setMinutes(SlaTarget target, SlaTargetDto values) {
        target.setFirstResponseMinutes(values.firstResponseMinutes());
        target.setResolutionMinutes(values.resolutionMinutes());
    }
}
