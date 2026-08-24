package com.travelhub.backend.cart.dto.response;

import java.util.List;

public record CartResponse(String sessionId, List<CartItemResponse> items) {
}
