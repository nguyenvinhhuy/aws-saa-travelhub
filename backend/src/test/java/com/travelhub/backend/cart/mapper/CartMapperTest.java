package com.travelhub.backend.cart.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.travelhub.backend.cart.domain.CartItem;
import com.travelhub.backend.cart.domain.CartSession;
import com.travelhub.backend.cart.dto.response.CartResponse;

class CartMapperTest {

    private final CartMapper mapper = new CartMapperImpl();

    @Test
    void toResponse_mapsSessionIdAndNestedItems() {
        CartItem item = new CartItem();
        item.setTourId(10L);
        item.setQuantity(2);
        item.setUnitPrice(BigDecimal.valueOf(100));

        CartSession cart = new CartSession();
        cart.setSessionId("1");
        cart.setItems(List.of(item));

        CartResponse response = mapper.toResponse(cart);

        assertThat(response.sessionId()).isEqualTo("1");
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).tourId()).isEqualTo(10L);
        assertThat(response.items().get(0).quantity()).isEqualTo(2);
        assertThat(response.items().get(0).unitPrice()).isEqualByComparingTo(BigDecimal.valueOf(100));
    }
}
