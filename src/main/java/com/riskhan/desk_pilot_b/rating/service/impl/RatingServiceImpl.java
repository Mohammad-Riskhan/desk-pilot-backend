package com.riskhan.desk_pilot_b.rating.service.impl;

import com.riskhan.desk_pilot_b.rating.dto.RatingDto;
import com.riskhan.desk_pilot_b.rating.entity.Rating;
import com.riskhan.desk_pilot_b.rating.repository.RatingRepository;
import com.riskhan.desk_pilot_b.rating.service.RatingService;
import com.riskhan.desk_pilot_b.ticket.entity.Ticket;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RatingServiceImpl implements RatingService {

    private final RatingRepository ratingRepository;

    @Override
    @Transactional
    public void add(Ticket ticket, RatingDto values) {
        Rating rating = new Rating();
        rating.setTenantId(ticket.getTenantId());
        rating.setTicketId(ticket.getId());
        rating.setStars(values.stars());
        rating.setComment(values.comment() == null || values.comment().isBlank() ? null : values.comment().trim());
        ratingRepository.save(rating);
    }

    @Override
    public Optional<RatingDto> find(Ticket ticket) {
        return ratingRepository.findByTicketIdAndTenantId(ticket.getId(), ticket.getTenantId())
                .map(rating -> new RatingDto(rating.getStars(), rating.getComment()));
    }
}
