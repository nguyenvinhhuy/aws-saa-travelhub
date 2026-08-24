package com.travelhub.backend.cart.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.travelhub.backend.booking.dto.response.BookingResponse;
import com.travelhub.backend.cart.dto.request.AddCartItemRequest;
import com.travelhub.backend.cart.dto.response.CartResponse;
import com.travelhub.backend.cart.service.CartService;
import com.travelhub.backend.common.security.JwtPrincipal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    /**
     * Fetches the current user's cart.
     *
     * @param principal the authenticated user
     * @return the cart
     */
    @GetMapping
    public CartResponse getCart(@AuthenticationPrincipal JwtPrincipal principal) {
        return cartService.getCart(principal.userId());
    }

    /**
     * Adds a tour to the current user's cart.
     *
     * @param principal the authenticated user
     * @param request the item to add
     * @return the updated cart
     */
    @PostMapping("/items")
    public CartResponse addItem(
            @AuthenticationPrincipal JwtPrincipal principal, @Valid @RequestBody AddCartItemRequest request) {
        return cartService.addItem(principal.userId(), request);
    }

    /**
     * Removes a tour from the current user's cart.
     *
     * @param principal the authenticated user
     * @param tourId id of the tour to remove
     * @return the updated cart
     */
    @DeleteMapping("/items/{tourId}")
    public CartResponse removeItem(@AuthenticationPrincipal JwtPrincipal principal, @PathVariable Long tourId) {
        return cartService.removeItem(principal.userId(), tourId);
    }

    /**
     * Clears the current user's cart.
     *
     * @param principal the authenticated user
     */
    @DeleteMapping
    public void clearCart(@AuthenticationPrincipal JwtPrincipal principal) {
        cartService.clearCart(principal.userId());
    }

    /**
     * Converts every item in the current user's cart into a booking, then clears the cart.
     *
     * @param principal the authenticated user
     * @return the created bookings
     */
    @PostMapping("/checkout")
    public List<BookingResponse> checkout(@AuthenticationPrincipal JwtPrincipal principal) {
        return cartService.checkout(principal.userId());
    }
}
