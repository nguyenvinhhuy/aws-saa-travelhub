package com.travelhub.backend.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateBookingRequest(
        @NotNull Long tourId,
        @NotNull @Positive Integer numberOfGuests) {
}
