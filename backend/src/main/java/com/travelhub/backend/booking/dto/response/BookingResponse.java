package com.travelhub.backend.booking.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

import com.travelhub.backend.booking.domain.BookingStatus;

public record BookingResponse(
        Long id,
        Long userId,
        Long tourId,
        String tourName,
        Integer numberOfGuests,
        BigDecimal totalPrice,
        BookingStatus status,
        Instant createdAt) {
}
