package com.riskhan.desk_pilot_b.rating.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** What a customer thought of the help on a ticket. The comment is optional. */
public record RatingDto(@Min(1) @Max(5) int stars, @Size(max = 1000) String comment) {
}
