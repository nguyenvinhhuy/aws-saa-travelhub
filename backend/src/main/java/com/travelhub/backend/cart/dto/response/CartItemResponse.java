package com.travelhub.backend.cart.dto.response;

import java.math.BigDecimal;

public record CartItemResponse(Long tourId, Integer quantity, BigDecimal unitPrice) {
}
