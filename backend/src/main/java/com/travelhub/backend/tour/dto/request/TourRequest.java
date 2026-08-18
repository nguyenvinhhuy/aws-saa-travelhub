package com.travelhub.backend.tour.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record TourRequest(
        @NotBlank String name,
        String description,
        @NotBlank String destination,
        @NotNull @Positive BigDecimal price,
        @NotNull @Positive Integer durationDays,
        @NotNull @PositiveOrZero Integer availableSlots,
        @NotNull @FutureOrPresent LocalDate startDate) {
}
