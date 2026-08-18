package com.travelhub.backend.tour.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TourResponse(
        Long id,
        String name,
        String description,
        String destination,
        BigDecimal price,
        Integer durationDays,
        Integer availableSlots,
        LocalDate startDate) {
}
