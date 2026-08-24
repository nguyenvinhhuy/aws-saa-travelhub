package com.travelhub.backend.cart.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddCartItemRequest(
        @NotNull Long tourId,
        @NotNull @Positive Integer quantity) {
}
