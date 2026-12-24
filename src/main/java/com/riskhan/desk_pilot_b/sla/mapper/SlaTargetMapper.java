package com.riskhan.desk_pilot_b.sla.mapper;

import com.riskhan.desk_pilot_b.sla.dto.SlaTargetDto;
import com.riskhan.desk_pilot_b.sla.entity.SlaTarget;
import org.springframework.stereotype.Component;

@Component
public class SlaTargetMapper {

    public SlaTargetDto toDto(SlaTarget target) {
        return new SlaTargetDto(
                target.getPriority(), target.getFirstResponseMinutes(), target.getResolutionMinutes());
    }
}
