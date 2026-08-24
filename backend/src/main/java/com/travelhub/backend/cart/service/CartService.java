package com.travelhub.backend.cart.service;

import java.util.List;

import com.travelhub.backend.booking.dto.response.BookingResponse;
import com.travelhub.backend.cart.dto.request.AddCartItemRequest;
import com.travelhub.backend.cart.dto.response.CartResponse;

public interface CartService {

    /**
     * Fetches the current user's cart, treating a missing cart as empty.
     *
     * @param userId id of the cart owner
     * @return the cart
     */
    CartResponse getCart(Long userId);

    /**
     * Adds a tour to the user's cart, merging quantity if the tour is already present.
     *
     * @param userId id of the cart owner
     * @param request the item to add
     * @return the updated cart
     */
    CartResponse addItem(Long userId, AddCartItemRequest request);

    /**
     * Removes a tour from the user's cart.
     *
     * @param userId id of the cart owner
     * @param tourId id of the tour to remove
     * @return the updated cart
     */
    CartResponse removeItem(Long userId, Long tourId);

    /**
     * Clears the user's cart.
     *
     * @param userId id of the cart owner
     */
    void clearCart(Long userId);

    /**
     * Converts every item in the user's cart into a booking, then clears the cart.
     *
     * @param userId id of the cart owner
     * @return the created bookings
     */
    List<BookingResponse> checkout(Long userId);
}
