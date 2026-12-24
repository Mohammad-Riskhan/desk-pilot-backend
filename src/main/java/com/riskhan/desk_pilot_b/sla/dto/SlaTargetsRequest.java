package com.riskhan.desk_pilot_b.sla.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** One target for each of the four priorities. */
public record SlaTargetsRequest(@NotNull @Valid List<@NotNull SlaTargetDto> targets) {
}
