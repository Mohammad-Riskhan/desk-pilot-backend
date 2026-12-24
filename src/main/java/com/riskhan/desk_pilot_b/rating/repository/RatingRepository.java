package com.riskhan.desk_pilot_b.rating.repository;

import com.riskhan.desk_pilot_b.rating.entity.Rating;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingRepository extends JpaRepository<Rating, UUID> {

    Optional<Rating> findByTicketIdAndTenantId(UUID ticketId, UUID tenantId);
}
