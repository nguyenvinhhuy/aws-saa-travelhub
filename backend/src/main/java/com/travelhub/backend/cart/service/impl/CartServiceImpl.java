package com.travelhub.backend.cart.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.travelhub.backend.booking.dto.request.CreateBookingRequest;
import com.travelhub.backend.booking.dto.response.BookingResponse;
import com.travelhub.backend.booking.service.BookingService;
import com.travelhub.backend.cart.domain.CartItem;
import com.travelhub.backend.cart.domain.CartSession;
import com.travelhub.backend.cart.dto.request.AddCartItemRequest;
import com.travelhub.backend.cart.dto.response.CartResponse;
import com.travelhub.backend.cart.mapper.CartMapper;
import com.travelhub.backend.cart.repository.CartRepository;
import com.travelhub.backend.cart.service.CartService;
import com.travelhub.backend.common.exception.BadRequestException;
import com.travelhub.backend.tour.domain.Tour;
import com.travelhub.backend.tour.service.TourService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private static final long CART_TTL_SECONDS = 7 * 24 * 60 * 60;

    private final CartRepository cartRepository;
    private final CartMapper cartMapper;
    private final TourService tourService;
    private final BookingService bookingService;

    @Override
    public CartResponse getCart(Long userId) {
        return cartMapper.toResponse(getOrCreateCart(userId));
    }

    @Override
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        Tour tour = tourService.getTourEntityOrThrow(request.tourId());
        CartSession cart = getOrCreateCart(userId);

        CartItem existing = cart.getItems().stream()
                .filter(item -> item.getTourId().equals(request.tourId()))
                .findFirst()
                .orElse(null);
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + request.quantity());
        } else {
            CartItem item = new CartItem();
            item.setTourId(tour.getId());
            item.setQuantity(request.quantity());
            item.setUnitPrice(tour.getPrice());
            cart.getItems().add(item);
        }

        return cartMapper.toResponse(saveWithFreshTtl(cart));
    }

    @Override
    public CartResponse removeItem(Long userId, Long tourId) {
        CartSession cart = getOrCreateCart(userId);
        cart.getItems().removeIf(item -> item.getTourId().equals(tourId));
        return cartMapper.toResponse(saveWithFreshTtl(cart));
    }

    @Override
    public void clearCart(Long userId) {
        cartRepository.deleteBySessionId(String.valueOf(userId));
    }

    @Override
    public List<BookingResponse> checkout(Long userId) {
        CartSession cart = getOrCreateCart(userId);
        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }

        // Each booking commits on its own; a failure partway through leaves earlier bookings intact
        // and the cart uncleared, so the user can retry checkout without losing what already succeeded.
        List<BookingResponse> bookings = cart.getItems().stream()
                .map(item -> bookingService.createBooking(
                        userId, new CreateBookingRequest(item.getTourId(), item.getQuantity())))
                .collect(Collectors.toList());

        clearCart(userId);
        return bookings;
    }

    private CartSession getOrCreateCart(Long userId) {
        // Cart is per authenticated user, not an anonymous browser session, so the user id doubles as
        // the DynamoDB partition key.
        CartSession cart = cartRepository.findBySessionId(String.valueOf(userId));
        if (cart == null) {
            cart = new CartSession();
            cart.setSessionId(String.valueOf(userId));
            cart.setItems(new ArrayList<>());
        }
        return cart;
    }

    private CartSession saveWithFreshTtl(CartSession cart) {
        Instant now = Instant.now();
        cart.setUpdatedAt(now.getEpochSecond());
        cart.setExpiresAt(now.plusSeconds(CART_TTL_SECONDS).getEpochSecond());
        return cartRepository.save(cart);
    }
}
