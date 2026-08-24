package com.travelhub.backend.cart.mapper;

import org.mapstruct.Mapper;

import com.travelhub.backend.cart.domain.CartItem;
import com.travelhub.backend.cart.domain.CartSession;
import com.travelhub.backend.cart.dto.response.CartItemResponse;
import com.travelhub.backend.cart.dto.response.CartResponse;

@Mapper(componentModel = "spring")
public interface CartMapper {

    /**
     * Converts a cart session into its API response representation.
     *
     * @param cartSession the cart session
     * @return the response DTO
     */
    CartResponse toResponse(CartSession cartSession);

    /**
     * Converts a cart item into its API response representation.
     *
     * @param cartItem the cart item
     * @return the response DTO
     */
    CartItemResponse toResponse(CartItem cartItem);
}
